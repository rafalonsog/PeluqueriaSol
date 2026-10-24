package com.solgarcia.estilista.ui.agenda

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.CitaServicio
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.datos.ModoBorradoSerie
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.hoyEpoch
import com.solgarcia.estilista.util.lunesDe
import com.solgarcia.estilista.util.primerDia
import com.solgarcia.estilista.util.ultimoDia
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

/**
 * Estado de la agenda. Se comparte entre las vistas de día, semana y mes,
 * de modo que al cambiar de vista se conserva el día que se estaba mirando.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    private val _dia = MutableStateFlow(hoyEpoch())
    val dia: StateFlow<Long> = _dia.asStateFlow()

    fun irA(fecha: Long) {
        _dia.value = fecha
    }

    fun irAHoy() {
        _dia.value = hoyEpoch()
    }

    fun diaAnterior() {
        _dia.value = _dia.value.aFecha().minusDays(1).toEpochDay()
    }

    fun diaSiguiente() {
        _dia.value = _dia.value.aFecha().plusDays(1).toEpochDay()
    }

    fun semanaAnterior() {
        _dia.value = _dia.value.aFecha().minusWeeks(1).toEpochDay()
    }

    fun semanaSiguiente() {
        _dia.value = _dia.value.aFecha().plusWeeks(1).toEpochDay()
    }

    fun mesAnterior() {
        _dia.value = YearMonth.from(_dia.value.aFecha()).minusMonths(1).atDay(1).toEpochDay()
    }

    fun mesSiguiente() {
        _dia.value = YearMonth.from(_dia.value.aFecha()).plusMonths(1).atDay(1).toEpochDay()
    }

    val citasDelDia: StateFlow<List<Cita>> =
        _dia.flatMapLatest { repositorio.observarCitasDelDia(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val citasDeLaSemana: StateFlow<List<Cita>> =
        _dia.flatMapLatest { fecha ->
            val lunes = lunesDe(fecha.aFecha()).toEpochDay()
            repositorio.observarCitasEnRango(lunes, lunes + 6)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val citasDelMes: StateFlow<List<Cita>> =
        _dia.flatMapLatest { fecha ->
            val mes = YearMonth.from(fecha.aFecha())
            repositorio.observarCitasEnRango(mes.primerDia(), mes.ultimoDia())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val actividadesDelDia: StateFlow<List<Actividad>> =
        _dia.flatMapLatest { repositorio.observarActividadesDelDia(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val actividadesDeLaSemana: StateFlow<List<Actividad>> =
        _dia.flatMapLatest { fecha ->
            val lunes = lunesDe(fecha.aFecha()).toEpochDay()
            repositorio.observarActividadesEnRango(lunes, lunes + 6)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val actividadesDelMes: StateFlow<List<Actividad>> =
        _dia.flatMapLatest { fecha ->
            val mes = YearMonth.from(fecha.aFecha())
            repositorio.observarActividadesEnRango(mes.primerDia(), mes.ultimoDia())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val clientes: StateFlow<Map<Long, Cliente>> =
        repositorio.observarClientes()
            .map { lista -> lista.associateBy { it.id } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val servicios = repositorio.observarServicios()

    suspend fun marcarPagada(cita: Cita, importeCentimos: Int, metodo: MetodoPago) =
        repositorio.marcarPagada(cita, importeCentimos, metodo)

    suspend fun marcarPendienteDePago(cita: Cita, importeCentimos: Int) =
        repositorio.marcarPendienteDePago(cita, importeCentimos)

    suspend fun cancelar(cita: Cita) = repositorio.cancelar(cita)

    suspend fun reabrir(cita: Cita) = repositorio.reabrir(cita)

    suspend fun borrar(cita: Cita, modo: ModoBorradoSerie) = repositorio.borrarCita(cita, modo)

    suspend fun cita(id: Long): Cita? = repositorio.cita(id)

    suspend fun serviciosDeCita(citaId: Long): List<CitaServicio> =
        repositorio.serviciosDeCita(citaId)

    suspend fun actividad(id: Long): Actividad? = repositorio.actividad(id)

    suspend fun borrarActividad(actividad: Actividad) = repositorio.borrarActividad(actividad)

    /** Datos resumidos de un conjunto de citas, para las tarjetas de cabecera. */
    fun resumen(citas: List<Cita>): ResumenCitas {
        val activas = citas.filter { it.estado != EstadoCita.CANCELADO }
        val cobrado = activas.filter { it.estado == EstadoCita.PAGADO }
            .sumOf { it.importeCobradoCentimos ?: 0 }
        val pendiente = activas.filter { it.estado == EstadoCita.PENDIENTE_PAGO }
            .sumOf { it.importePrevistoCentimos }
        val sinCerrar = activas.count { it.estado == EstadoCita.PENDIENTE_REALIZAR }
        return ResumenCitas(
            total = activas.size,
            cobradoCentimos = cobrado,
            pendienteCentimos = pendiente,
            sinCerrar = sinCerrar,
        )
    }
}

data class ResumenCitas(
    val total: Int = 0,
    val cobradoCentimos: Int = 0,
    val pendienteCentimos: Int = 0,
    val sinCerrar: Int = 0,
)
