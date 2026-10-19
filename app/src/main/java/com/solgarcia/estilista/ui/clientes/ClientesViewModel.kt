package com.solgarcia.estilista.ui.clientes

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.modelo.EstadoCita
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ClientesViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    fun buscar(texto: String) {
        _busqueda.value = texto
    }

    val clientes: StateFlow<List<Cliente>> =
        _busqueda.flatMapLatest { repositorio.observarClientes(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun borrar(cliente: Cliente) = repositorio.borrarCliente(cliente)
}

@OptIn(ExperimentalCoroutinesApi::class)
class EditorClienteViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    private var cargado = false

    var clienteId by mutableStateOf(-1L)
        private set
    var nombre by mutableStateOf("")
    var telefono by mutableStateOf("")
    /** Dirección del cliente. Es la que se copia a las citas nuevas. */
    var ubicacion by mutableStateOf("")
    var notas by mutableStateOf("")
    var listo by mutableStateOf(false)
        private set

    private val idActual = MutableStateFlow(-1L)

    val citas: StateFlow<List<Cita>> = idActual
        .flatMapLatest { id ->
            if (id > 0) repositorio.observarCitasDeCliente(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val esEdicion: Boolean get() = clienteId > 0
    val puedeGuardar: Boolean get() = nombre.isNotBlank()

    fun cargar(id: Long) {
        if (cargado) return
        cargado = true

        if (id > 0) {
            clienteId = id
            idActual.value = id
            viewModelScope.launch {
                repositorio.cliente(id)?.let { cliente ->
                    nombre = cliente.nombre
                    telefono = cliente.telefono.orEmpty()
                    ubicacion = cliente.ubicacion.orEmpty()
                    notas = cliente.notas.orEmpty()
                }
                listo = true
            }
        } else {
            listo = true
        }
    }

    suspend fun guardar(): Long {
        val existente = if (clienteId > 0) repositorio.cliente(clienteId) else null
        val datos = (existente ?: Cliente(nombre = "")).copy(
            nombre = nombre.trim(),
            telefono = telefono.trim().ifBlank { null },
            ubicacion = ubicacion.trim().ifBlank { null },
            notas = notas.trim().ifBlank { null },
        )
        val id = repositorio.guardarCliente(datos)
        clienteId = id
        idActual.value = id
        return id
    }

    suspend fun borrar() {
        repositorio.cliente(clienteId)?.let { repositorio.borrarCliente(it) }
    }
}

/** Datos resumidos del historial de un cliente. */
data class ResumenCliente(
    val numeroCitas: Int = 0,
    val cobradoCentimos: Int = 0,
    val pendienteCentimos: Int = 0,
    val ultimaVisita: Long? = null,
)

fun resumirCliente(citas: List<Cita>): ResumenCliente = ResumenCliente(
    numeroCitas = citas.count { it.estado != EstadoCita.CANCELADO },
    cobradoCentimos = citas.filter { it.estado == EstadoCita.PAGADO }
        .sumOf { it.importeCobradoCentimos ?: 0 },
    pendienteCentimos = citas.filter { it.estado == EstadoCita.PENDIENTE_PAGO }
        .sumOf { it.importePrevistoCentimos },
    ultimaVisita = citas.filter { it.estado == EstadoCita.PAGADO }.maxOfOrNull { it.fecha },
)
