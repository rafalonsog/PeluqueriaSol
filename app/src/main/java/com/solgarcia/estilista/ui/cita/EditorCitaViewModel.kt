package com.solgarcia.estilista.ui.cita

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.CitaServicio
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.datos.ModoBorradoSerie
import com.solgarcia.estilista.datos.ModoEdicionSerie
import com.solgarcia.estilista.datos.Repositorio
import com.solgarcia.estilista.datos.Servicio
import com.solgarcia.estilista.datos.Solape
import com.solgarcia.estilista.datos.solapesDe
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.util.hoyEpoch
import com.solgarcia.estilista.util.resumenDeServicios
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Formulario para crear o editar una cita. */
class EditorCitaViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(app) {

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

    /**
     * Servicios de la cita. Cada línea guarda su propio precio y duración, así
     * que se pueden ajustar solo para esta cita sin tocar el catálogo.
     */
    var lineas by mutableStateOf<List<CitaServicio>>(emptyList())
        private set

    // La fecha y la hora se leen de la ruta nada más crear el ViewModel. Así,
    // al abrir una cita desde un día concreto, ese día ya está puesto en el
    // primer fotograma y no se ve un parpadeo con la fecha de hoy.
    var fecha by mutableStateOf(
        savedStateHandle.get<Long>("fecha")?.takeIf { it > 0 } ?: hoyEpoch()
    )
    var horaMinutos by mutableStateOf(
        savedStateHandle.get<Int>("hora")?.takeIf { it >= 0 } ?: (10 * 60)
    )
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
    val duracion: Int get() = lineas.sumOf { it.duracionMinutos }
    val importeCentimos: Int get() = lineas.sumOf { it.precioCentimos }
    val tituloServicio: String get() = resumenDeServicios(lineas.map { it.nombre })
    val servicioId: Long? get() = lineas.firstOrNull()?.servicioId
    val puedeGuardar: Boolean
        get() = lineas.isNotEmpty() &&
            lineas.all { it.nombre.isNotBlank() && it.duracionMinutos in 5..600 }

    fun cargar(citaIdArg: Long, fechaArg: Long, horaArg: Int) {
        if (cargado) return
        cargado = true
        // La fecha y la hora se aplican antes de consultar la base de datos.
        // Así la pantalla no enseña un instante la fecha de hoy cuando se ha
        // abierto la cita desde otro día de la agenda.
        if (citaIdArg <= 0) {
            if (fechaArg > 0) fecha = fechaArg
            if (horaArg >= 0) horaMinutos = horaArg
        }
        viewModelScope.launch {
            if (citaIdArg > 0) {
                repositorio.cita(citaIdArg)?.let { cita ->
                    poblar(cita)
                    lineas = repositorio.serviciosDeCita(cita.id)
                        .ifEmpty { listOf(lineaDe(cita)) }
                        .filter { it.nombre.isNotBlank() }
                        .mapIndexed { indice, linea -> linea.copy(orden = indice) }
                }
            } else {
                repositorio.serviciosActivos().firstOrNull()?.let { servicio ->
                    lineas = listOf(lineaDe(servicio, 0))
                }
            }
            listo = true
        }
    }

    private fun poblar(cita: Cita) {
        citaId = cita.id
        serieId = cita.serieId
        estadoOriginal = cita.estado
        clienteId = cita.clienteId
        fecha = cita.fecha
        horaMinutos = cita.horaMinutos
        ubicacion = cita.ubicacion.orEmpty()
        enCasa = cita.enCasa
        notas = cita.notas.orEmpty()
    }

    private fun lineaDe(servicio: Servicio, orden: Int): CitaServicio = CitaServicio(
        citaId = citaId.takeIf { it > 0 } ?: 0,
        servicioId = servicio.id,
        nombre = servicio.nombre,
        precioCentimos = servicio.precioCentimos.coerceAtLeast(0),
        duracionMinutos = servicio.duracionMinutos.coerceIn(5, 600),
        orden = orden,
    )

    private fun lineaDe(cita: Cita): CitaServicio = CitaServicio(
        citaId = cita.id,
        servicioId = cita.servicioId,
        nombre = cita.tituloServicio,
        precioCentimos = cita.importePrevistoCentimos.coerceAtLeast(0),
        duracionMinutos = cita.duracionMinutos.coerceIn(5, 600),
        orden = 0,
    )

    /**
     * Aplica la selección del selector múltiple. Conserva el precio y la
     * duración que ya se hubieran ajustado en las líneas que siguen elegidas.
     */
    fun seleccionarServicios(
        seleccionados: List<Servicio>,
        disponibles: List<Servicio> = seleccionados,
    ) {
        val idsDisponibles = disponibles.map { it.id }.toSet()
        val idsElegidos = seleccionados.map { it.id }.toSet()
        // Las líneas antiguas sin servicio de catálogo (por ejemplo, las que
        // vienen de una importación) no se pueden volver a marcar en el
        // selector, pero tampoco deben desaparecer al añadir otro servicio.
        val sinCatalogo = lineas.filter { linea ->
            linea.servicioId == null || linea.servicioId !in idsDisponibles
        }
        val existentes = lineas.filter { linea ->
            linea.servicioId?.let { it in idsElegidos } == true
        }
        val nuevos = seleccionados.filter { servicio ->
            lineas.none { it.servicioId == servicio.id }
        }
        lineas = (sinCatalogo + existentes + nuevos.map { lineaDe(it, 0) })
            .mapIndexed { indice, linea -> linea.copy(orden = indice) }
    }

    fun quitarLinea(indice: Int) {
        lineas = lineas
            .filterIndexed { posicion, _ -> posicion != indice }
            .mapIndexed { posicion, linea -> linea.copy(orden = posicion) }
    }

    fun actualizarLinea(indice: Int, precioCentimos: Int, duracionMinutos: Int) {
        lineas = lineas.mapIndexed { posicion, linea ->
            if (posicion != indice) {
                linea
            } else {
                linea.copy(
                    precioCentimos = precioCentimos.coerceAtLeast(0),
                    duracionMinutos = duracionMinutos.coerceIn(5, 600),
                )
            }
        }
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

    /** Entradas de ese día que se cruzan con esta cita. */
    suspend fun solapes(): List<Solape> {
        val inicio = horaMinutos
        return solapesDe(
            inicioMinutos = inicio,
            finMinutos = inicio + duracion,
            citasDelDia = repositorio.citasDelDiaAhora(fecha),
            actividadesDelDia = repositorio.actividadesDelDiaAhora(fecha),
            citaExcluida = citaId.takeIf { it > 0 },
        )
    }

    /** Guarda los cambios. El modo indica qué hacer con el resto de la serie. */
    suspend fun guardar(modo: ModoEdicionSerie = ModoEdicionSerie.SOLO_ESTA) {
        val lineasFinales = lineas.mapIndexed { indice, linea -> linea.copy(orden = indice) }
        val resumen = resumenDeServicios(lineasFinales.map { it.nombre })
        val duracionFinal = lineasFinales.sumOf { it.duracionMinutos }
        val importeFinal = lineasFinales.sumOf { it.precioCentimos }
        val servicioPrincipal = lineasFinales.firstOrNull()?.servicioId
        val notasFinal = notas.trim().ifBlank { null }
        val ubicacionFinal = ubicacion.trim().ifBlank { null }

        if (citaId > 0) {
            val original = repositorio.cita(citaId) ?: return
            repositorio.editarCita(
                original.copy(
                    clienteId = clienteId,
                    servicioId = servicioPrincipal,
                    tituloServicio = resumen,
                    fecha = fecha,
                    horaMinutos = horaMinutos,
                    duracionMinutos = duracionFinal,
                    importePrevistoCentimos = importeFinal,
                    ubicacion = ubicacionFinal,
                    enCasa = enCasa,
                    notas = notasFinal,
                ),
                lineasFinales,
                modo,
            )
            return
        }

        if (repetir) {
            repetirSerie(duracionFinal, importeFinal, ubicacionFinal, notasFinal, lineasFinales)
        } else {
            repositorio.guardarCitaSuelta(
                Cita(
                    clienteId = clienteId,
                    servicioId = servicioPrincipal,
                    tituloServicio = resumen,
                    fecha = fecha,
                    horaMinutos = horaMinutos,
                    duracionMinutos = duracionFinal,
                    importePrevistoCentimos = importeFinal,
                    ubicacion = ubicacionFinal,
                    enCasa = enCasa,
                    notas = notasFinal,
                ),
                lineasFinales,
            )
        }
    }

    private suspend fun repetirSerie(
        duracion: Int,
        importe: Int,
        ubicacionFinal: String?,
        notas: String?,
        lineas: List<CitaServicio>,
    ) {
        repositorio.crearSerie(
            clienteId = clienteId,
            servicioId = lineas.firstOrNull()?.servicioId,
            tituloServicio = resumenDeServicios(lineas.map { it.nombre }),
            duracionMinutos = duracion,
            horaMinutos = horaMinutos,
            importeCentimos = importe,
            ubicacion = ubicacionFinal,
            enCasa = enCasa,
            notas = notas,
            primerDia = fecha,
            intervaloDias = (semanasTexto.toIntOrNull() ?: 4).coerceIn(1, 52) * 7,
            ocurrencias = (ocurrenciasTexto.toIntOrNull() ?: 20).coerceIn(2, 200),
            lineas = lineas,
        )
    }

    suspend fun borrar(modo: ModoBorradoSerie) {
        val original = repositorio.cita(citaId) ?: return
        repositorio.borrarCita(original, modo)
    }
}
