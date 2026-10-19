package com.solgarcia.estilista.ui.movimientos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.datos.Gasto
import com.solgarcia.estilista.datos.IngresoRapido
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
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

/** Una fila del listado de ingresos: puede venir de una cita o de un cobro suelto. */
data class FilaIngreso(
    val fecha: Long,
    val concepto: String,
    val detalle: String?,
    val importeCentimos: Int,
    val metodoPago: MetodoPago?,
    val cita: Cita? = null,
    val rapido: IngresoRapido? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MovimientosViewModel(app: Application) : AndroidViewModel(app) {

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

    val citasDelMes: StateFlow<List<Cita>> = _mes
        .flatMapLatest { repositorio.observarCitasEnRango(it.primerDia(), it.ultimoDia()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rapidosDelMes: StateFlow<List<IngresoRapido>> = _mes
        .flatMapLatest { repositorio.observarIngresosRapidos(it.primerDia(), it.ultimoDia()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val gastosDelMes: StateFlow<List<Gasto>> = _mes
        .flatMapLatest { repositorio.observarGastos(it.primerDia(), it.ultimoDia()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val clientes: StateFlow<Map<Long, Cliente>> = repositorio.observarClientes()
        .map { lista -> lista.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Ingresos del mes: citas cobradas más cobros sueltos, de lo más reciente a lo más antiguo. */
    fun filasDeIngresos(
        citas: List<Cita>,
        rapidos: List<IngresoRapido>,
        nombres: Map<Long, Cliente>,
    ): List<FilaIngreso> {
        val deCitas = citas
            .filter { it.estado == EstadoCita.PAGADO }
            .map { cita ->
                FilaIngreso(
                    fecha = cita.fecha,
                    concepto = cita.tituloServicio,
                    detalle = cita.clienteId?.let { nombres[it]?.nombre },
                    importeCentimos = cita.importeCobradoCentimos ?: 0,
                    metodoPago = cita.metodoPago,
                    cita = cita,
                )
            }
        val deRapidos = rapidos.map { rapido ->
            FilaIngreso(
                fecha = rapido.fecha,
                concepto = rapido.concepto,
                detalle = "Cobro suelto",
                importeCentimos = rapido.importeCentimos,
                metodoPago = rapido.metodoPago,
                rapido = rapido,
            )
        }
        return (deCitas + deRapidos).sortedWith(
            compareByDescending<FilaIngreso> { it.fecha }.thenByDescending { it.importeCentimos }
        )
    }

    val totalPendienteDePago: StateFlow<Int> = citasDelMes
        .map { citas ->
            citas.filter { it.estado == EstadoCita.PENDIENTE_PAGO }
                .sumOf { it.importePrevistoCentimos }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    suspend fun guardarIngresoRapido(ingreso: IngresoRapido) =
        repositorio.guardarIngresoRapido(ingreso)

    suspend fun borrarIngresoRapido(ingreso: IngresoRapido) =
        repositorio.borrarIngresoRapido(ingreso)

    suspend fun guardarGasto(gasto: Gasto) = repositorio.guardarGasto(gasto)

    suspend fun borrarGasto(gasto: Gasto) = repositorio.borrarGasto(gasto)
}
