package com.solgarcia.estilista.ui.informes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.CitaServicio
import com.solgarcia.estilista.datos.Gasto
import com.solgarcia.estilista.datos.IngresoRapido
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.util.MESES_CORTOS
import com.solgarcia.estilista.util.aFecha
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

/** Todo lo que se leerá para calcular los informes de un mes concreto. */
data class DatosInforme(
    val citas: List<Cita> = emptyList(),
    val servicios: List<CitaServicio> = emptyList(),
    val rapidos: List<IngresoRapido> = emptyList(),
    val gastos: List<Gasto> = emptyList(),
)

/** Un concepto con su importe acumulado (para los desgloses). */
data class ConceptoImporte(
    val nombre: String,
    val centimos: Int,
    val numero: Int = 0,
)

data class InformeMes(
    val mes: YearMonth,
    val ingresosCitasCentimos: Int = 0,
    val ingresosRapidosCentimos: Int = 0,
    val gastosCentimos: Int = 0,
    val pendienteCentimos: Int = 0,
    val numeroCitas: Int = 0,
    val numeroCitasCerradas: Int = 0,
    val porMetodo: List<ConceptoImporte> = emptyList(),
    val porServicio: List<ConceptoImporte> = emptyList(),
) {
    val ingresosCentimos: Int get() = ingresosCitasCentimos + ingresosRapidosCentimos
    val beneficioCentimos: Int get() = ingresosCentimos - gastosCentimos
}

data class ResumenAnual(
    val anio: Int,
    val meses: List<ConceptoImporte> = emptyList(),
    val ingresosCentimos: Int = 0,
    val gastosCentimos: Int = 0,
) {
    val beneficioCentimos: Int get() = ingresosCentimos - gastosCentimos

    /** Beneficio medio por mes con actividad. */
    val beneficioMedioMensual: Int
        get() {
            val conActividad = meses.filter { it.centimos != 0 }.size
            return if (conActividad == 0) 0 else (ingresosCentimos - gastosCentimos) / conActividad
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class InformesViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    private val _mes = MutableStateFlow(YearMonth.now())
    val mes: StateFlow<YearMonth> = _mes.asStateFlow()

    fun mesAnterior() {
        _mes.value = _mes.value.minusMonths(1)
    }

    fun mesSiguiente() {
        _mes.value = _mes.value.plusMonths(1)
    }

    fun irAlMesActual() {
        _mes.value = YearMonth.now()
    }

    val datos: StateFlow<DatosInforme> = _mes
        .flatMapLatest { mes ->
            val inicioAnio = mes.withMonth(1).atDay(1).toEpochDay()
            val finAnio = mes.withMonth(12).atEndOfMonth().toEpochDay()
            val inicioComparacion = mes.minusMonths(11).atDay(1).toEpochDay()
            val finComparacion = mes.atEndOfMonth().toEpochDay()
            val desde = minOf(inicioAnio, inicioComparacion)
            val hasta = maxOf(finAnio, finComparacion)

            combine(
                repositorio.observarCitasEnRango(desde, hasta),
                repositorio.observarServiciosDeCitasEnRango(desde, hasta),
                repositorio.observarIngresosRapidos(desde, hasta),
                repositorio.observarGastos(desde, hasta),
            ) { citas, servicios, rapidos, gastos ->
                DatosInforme(citas, servicios, rapidos, gastos)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DatosInforme())

    /**
     * Comparativa de los últimos meses, del más antiguo al más reciente. Se
     * compara el **beneficio** (ingresos menos gastos), no lo que se ha cobrado.
     */
    fun comparativa(mes: YearMonth, datos: DatosInforme, cuantos: Int = 6): List<ConceptoImporte> =
        (cuantos - 1 downTo 0).map { atras ->
            val objetivo = mes.minusMonths(atras.toLong())
            ConceptoImporte(
                nombre = "${MESES_CORTOS[objetivo.monthValue - 1]} ${objetivo.year}",
                centimos = beneficioDe(objetivo, datos),
            )
        }

    fun resumenAnual(anio: Int, datos: DatosInforme): ResumenAnual {
        val meses = (1..12).map { numeroMes ->
            val objetivo = YearMonth.of(anio, numeroMes)
            ConceptoImporte(
                nombre = MESES_CORTOS[numeroMes - 1],
                centimos = ingresosDe(objetivo, datos),
            )
        }
        val ingresos = meses.sumOf { it.centimos }
        val gastos = datos.gastos
            .filter { YearMonth.from(it.fecha.aFecha()).year == anio }
            .sumOf { it.importeCentimos }
        return ResumenAnual(anio = anio, meses = meses, ingresosCentimos = ingresos, gastosCentimos = gastos)
    }

    fun informe(mes: YearMonth, datos: DatosInforme): InformeMes {
        val citasDelMes = datos.citas.filter { YearMonth.from(it.fecha.aFecha()) == mes }
        val rapidosDelMes = datos.rapidos.filter { YearMonth.from(it.fecha.aFecha()) == mes }
        val gastosDelMes = datos.gastos.filter { YearMonth.from(it.fecha.aFecha()) == mes }

        val cobradas = citasDelMes.filter { it.estado == EstadoCita.PAGADO }
        val pendientes = citasDelMes.filter { it.estado == EstadoCita.PENDIENTE_PAGO }

        val porMetodo = MetodoPago.entries.map { metodo ->
            val deCitas = cobradas
                .filter { it.metodoPago == metodo }
                .sumOf { it.importeCobradoCentimos ?: 0 }
            val deRapidos = rapidosDelMes
                .filter { it.metodoPago == metodo }
                .sumOf { it.importeCentimos }
            ConceptoImporte(
                nombre = metodo.etiqueta,
                centimos = deCitas + deRapidos,
                numero = cobradas.count { it.metodoPago == metodo } +
                    rapidosDelMes.count { it.metodoPago == metodo },
            )
        }

        val lineasPorCita = datos.servicios.groupBy { it.citaId }
        val conceptos = mutableListOf<Pair<String, Int>>()
        cobradas.forEach { cita ->
            val lineas = lineasPorCita[cita.id].orEmpty()
            if (lineas.isEmpty()) {
                conceptos += cita.tituloServicio to (cita.importeCobradoCentimos ?: 0)
            } else {
                lineas.forEach { linea ->
                    conceptos += linea.nombre to linea.precioCentimos
                }
                // Si al cobrar se hizo un descuento o se ajustó el total, la
                // suma de los servicios no coincide con lo cobrado. Se muestra
                // aparte para que el desglose siga cuadrando con los ingresos.
                val cobrado = cita.importeCobradoCentimos ?: 0
                val ajuste = cobrado - lineas.sumOf { it.precioCentimos }
                if (ajuste != 0) conceptos += "Ajuste" to ajuste
            }
        }
        conceptos += rapidosDelMes.map { it.concepto to it.importeCentimos }
        val porServicio = conceptos
            .groupBy({ it.first }, { it.second })
            .map { (nombre, importes) ->
                ConceptoImporte(nombre = nombre, centimos = importes.sum(), numero = importes.size)
            }
            .filter { it.centimos != 0 }
            .sortedByDescending { it.centimos }

        return InformeMes(
            mes = mes,
            ingresosCitasCentimos = cobradas.sumOf { it.importeCobradoCentimos ?: 0 },
            ingresosRapidosCentimos = rapidosDelMes.sumOf { it.importeCentimos },
            gastosCentimos = gastosDelMes.sumOf { it.importeCentimos },
            pendienteCentimos = pendientes.sumOf { it.importePrevistoCentimos },
            numeroCitas = citasDelMes.count { it.estado != EstadoCita.CANCELADO },
            numeroCitasCerradas = cobradas.size,
            porMetodo = porMetodo.filter { it.centimos != 0 },
            porServicio = porServicio,
        )
    }

    private fun ingresosDe(mes: YearMonth, datos: DatosInforme): Int {
        val deCitas = datos.citas
            .filter { it.estado == EstadoCita.PAGADO && YearMonth.from(it.fecha.aFecha()) == mes }
            .sumOf { it.importeCobradoCentimos ?: 0 }
        val deRapidos = datos.rapidos
            .filter { YearMonth.from(it.fecha.aFecha()) == mes }
            .sumOf { it.importeCentimos }
        return deCitas + deRapidos
    }

    /** Gastos de un mes concreto. */
    private fun gastosDe(mes: YearMonth, datos: DatosInforme): Int =
        datos.gastos
            .filter { YearMonth.from(it.fecha.aFecha()) == mes }
            .sumOf { it.importeCentimos }

    /** Lo que queda al restar los gastos: el beneficio del mes. */
    private fun beneficioDe(mes: YearMonth, datos: DatosInforme): Int =
        ingresosDe(mes, datos) - gastosDe(mes, datos)

    val repositorioParaExportar get() = repositorio
}
