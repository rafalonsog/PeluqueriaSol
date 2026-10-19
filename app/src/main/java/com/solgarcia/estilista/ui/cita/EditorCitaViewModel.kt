package com.solgarcia.estilista.ui.cita

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.datos.ModoBorradoSerie
import com.solgarcia.estilista.datos.ModoEdicionSerie
import com.solgarcia.estilista.datos.Repositorio
import com.solgarcia.estilista.datos.Servicio
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.util.aCentimos
import com.solgarcia.estilista.util.eurosSinSimbolo
import com.solgarcia.estilista.util.hoyEpoch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Formulario para crear o editar una cita. */
class EditorCitaViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    val clientes: StateFlow<List<Cliente>> = repositorio.observarClientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val servicios: StateFlow<List<Servicio>> = repositorio.observarServicios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var cargado = false

    var citaId by mutableStateOf(-1L)
        private set
    var serieId by mutableStateOf<Long?>(null)
        private set
    var estadoOriginal by mutableStateOf(EstadoCita.PENDIENTE_REALIZAR)
        private set

    var clienteId by mutableStateOf<Long?>(null)
    var servicioId by mutableStateOf<Long?>(null)
    var tituloServicio by mutableStateOf("")
    var fecha by mutableStateOf(hoyEpoch())
    var horaMinutos by mutableStateOf(10 * 60)
    var duracionTexto by mutableStateOf("60")
    var importeTexto by mutableStateOf("")
    /** Dirección de la cita. Al elegir cliente se rellena con la suya. */
    var ubicacion by mutableStateOf("")
    /** Si está activo, esta cita se hace en casa de la peluquera. */
    var enCasa by mutableStateOf(false)
    var notas by mutableStateOf("")

    var repetir by mutableStateOf(false)
    var semanasTexto by mutableStateOf("4")
    var ocurrenciasTexto by mutableStateOf(Repositorio.OCURRENCIAS_POR_DEFECTO.toString())

    var listo by mutableStateOf(false)
        private set

    val esEdicion: Boolean get() = citaId > 0
    val duracion: Int get() = duracionTexto.toIntOrNull()?.coerceIn(5, 600) ?: 60
    val importeCentimos: Int get() = aCentimos(importeTexto) ?: 0
    val puedeGuardar: Boolean get() = tituloServicio.isNotBlank()

    fun cargar(citaIdArg: Long, fechaArg: Long, horaArg: Int) {
        if (cargado) return
        cargado = true
        viewModelScope.launch {
            if (citaIdArg > 0) {
                repositorio.cita(citaIdArg)?.let { poblar(it) }
            } else {
                if (fechaArg > 0) fecha = fechaArg
                if (horaArg >= 0) horaMinutos = horaArg
                repositorio.serviciosActivos().firstOrNull()?.let { aplicarServicio(it) }
            }
            listo = true
        }
    }

    private fun poblar(cita: Cita) {
        citaId = cita.id
        serieId = cita.serieId
        estadoOriginal = cita.estado
        clienteId = cita.clienteId
        servicioId = cita.servicioId
        tituloServicio = cita.tituloServicio
        fecha = cita.fecha
        horaMinutos = cita.horaMinutos
        duracionTexto = cita.duracionMinutos.toString()
        importeTexto = eurosSinSimbolo(cita.importePrevistoCentimos)
        ubicacion = cita.ubicacion.orEmpty()
        enCasa = cita.enCasa
        notas = cita.notas.orEmpty()
    }

    fun aplicarServicio(servicio: Servicio) {
        servicioId = servicio.id
        tituloServicio = servicio.nombre
        duracionTexto = servicio.duracionMinutos.toString()
        importeTexto = eurosSinSimbolo(servicio.precioCentimos)
    }

    fun quitarServicio() {
        servicioId = null
        tituloServicio = ""
    }

    /**
     * Elige un cliente. Si la cita todavía no tiene dirección propia, se copia
     * la del cliente, que es lo habitual.
     */
    fun aplicarCliente(cliente: Cliente?) {
        clienteId = cliente?.id
        val direccion = cliente?.ubicacion
        if (!direccion.isNullOrBlank() && ubicacion.isBlank()) {
            ubicacion = direccion
        }
    }

    /** Selecciona el cliente que se acaba de crear desde el editor de clientes. */
    fun seleccionarClienteNuevo(id: Long) {
        clienteId = id
        viewModelScope.launch {
            repositorio.cliente(id)?.let { aplicarCliente(it) }
        }
    }

    /** Guarda los cambios. El modo indica qué hacer con el resto de la serie. */
    suspend fun guardar(modo: ModoEdicionSerie = ModoEdicionSerie.SOLO_ESTA) {
        val duracionFinal = duracion
        val importeFinal = importeCentimos
        val notasFinal = notas.trim().ifBlank { null }
        val ubicacionFinal = ubicacion.trim().ifBlank { null }

        if (citaId > 0) {
            val original = repositorio.cita(citaId) ?: return
            repositorio.editarCita(
                original.copy(
                    clienteId = clienteId,
                    servicioId = servicioId,
                    tituloServicio = tituloServicio.trim(),
                    fecha = fecha,
                    horaMinutos = horaMinutos,
                    duracionMinutos = duracionFinal,
                    importePrevistoCentimos = importeFinal,
                    ubicacion = ubicacionFinal,
                    enCasa = enCasa,
                    notas = notasFinal,
                ),
                modo,
            )
            return
        }

        if (repetir) {
            repetirSerie(duracionFinal, importeFinal, ubicacionFinal, notasFinal)
        } else {
            repositorio.guardarCitaSuelta(
                Cita(
                    clienteId = clienteId,
                    servicioId = servicioId,
                    tituloServicio = tituloServicio.trim(),
                    fecha = fecha,
                    horaMinutos = horaMinutos,
                    duracionMinutos = duracionFinal,
                    importePrevistoCentimos = importeFinal,
                    ubicacion = ubicacionFinal,
                    enCasa = enCasa,
                    notas = notasFinal,
                )
            )
        }
    }

    private suspend fun repetirSerie(
        duracion: Int,
        importe: Int,
        ubicacionFinal: String?,
        notas: String?,
    ) {
        repositorio.crearSerie(
            clienteId = clienteId,
            servicioId = servicioId,
            tituloServicio = tituloServicio.trim(),
            duracionMinutos = duracion,
            horaMinutos = horaMinutos,
            importeCentimos = importe,
            ubicacion = ubicacionFinal,
            enCasa = enCasa,
            notas = notas,
            primerDia = fecha,
            intervaloDias = (semanasTexto.toIntOrNull() ?: 4).coerceIn(1, 52) * 7,
            ocurrencias = (ocurrenciasTexto.toIntOrNull() ?: 20).coerceIn(2, 200),
        )
    }

    suspend fun borrar(modo: ModoBorradoSerie) {
        val original = repositorio.cita(citaId) ?: return
        repositorio.borrarCita(original, modo)
    }
}
