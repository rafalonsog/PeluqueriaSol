package com.solgarcia.estilista.datos

import androidx.room.withTransaction
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.util.hoyEpoch
import com.solgarcia.estilista.util.resumenDeServicios
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Qué se hace con el resto de la serie al editar una cita repetida. */
enum class ModoEdicionSerie { SOLO_ESTA, ESTA_Y_SIGUIENTES, TODA_LA_SERIE }

/** Qué se hace con el resto de la serie al borrar una cita repetida. */
enum class ModoBorradoSerie { SOLO_ESTA, ESTA_Y_SIGUIENTES, TODA_LA_SERIE }

/**
 * Único punto de acceso a los datos. Aquí vive la lógica de negocio:
 * generación de citas repetidas, cambios de estado y ajustes.
 */
class Repositorio(private val db: BaseDatos) {

    private val clientes = db.clienteDao()
    private val servicios = db.servicioDao()
    private val citas = db.citaDao()
    private val citasServicios = db.citaServicioDao()
    private val actividades = db.actividadDao()
    private val series = db.serieDao()
    private val seriesServicios = db.serieServicioDao()
    private val ingresos = db.ingresoRapidoDao()
    private val gastos = db.gastoDao()
    private val ajustes = db.ajusteDao()

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    fun observarClientes(): Flow<List<Cliente>> = clientes.observarTodos()

    fun observarClientes(texto: String): Flow<List<Cliente>> =
        if (texto.isBlank()) clientes.observarTodos() else clientes.observarBusqueda(texto.trim())

    fun observarCliente(id: Long): Flow<Cliente?> = clientes.observarPorId(id)

    suspend fun cliente(id: Long): Cliente? = clientes.porId(id)

    fun observarServicios(): Flow<List<Servicio>> = servicios.observarTodos()

    fun observarCitasDelDia(fecha: Long): Flow<List<Cita>> = citas.observarDia(fecha)

    fun observarCitasEnRango(desde: Long, hasta: Long): Flow<List<Cita>> =
        citas.observarRango(desde, hasta)

    fun observarCita(id: Long): Flow<Cita?> = citas.observarPorId(id)

    suspend fun cita(id: Long): Cita? = citas.porId(id)

    suspend fun citasDelDiaAhora(fecha: Long): List<Cita> = citas.delDiaAhora(fecha)

    /** Servicios de una cita, en el orden en que se añadieron. */
    suspend fun serviciosDeCita(citaId: Long): List<CitaServicio> =
        citasServicios.deCita(citaId)

    /** Todos los servicios de cita, para exportarlos. */
    suspend fun serviciosDeCitasTodosAhora(): List<CitaServicio> =
        citasServicios.todasAhora()

    /** Servicios de las citas de un intervalo, para los informes. */
    fun observarServiciosDeCitasEnRango(desde: Long, hasta: Long): Flow<List<CitaServicio>> =
        citasServicios.observarEnRango(desde, hasta)

    /** Servicios que forman parte de una serie repetida. */
    suspend fun serviciosDeSerie(serieId: Long): List<SerieServicio> =
        seriesServicios.deSerie(serieId)

    /** Citas pendientes de un día, para la hoja de recordatorios de WhatsApp. */
    fun observarCitasPendientesDelDia(fecha: Long): Flow<List<Cita>> =
        citas.observarPendientesDelDia(fecha)

    /** Las pendientes de ese día que todavía no se han recordado. */
    suspend fun citasPendientesSinRecordar(fecha: Long): List<Cita> =
        citas.pendientesSinRecordarDelDia(fecha)

    fun observarActividadesDelDia(fecha: Long): Flow<List<Actividad>> =
        actividades.observarDia(fecha)

    fun observarActividadesEnRango(desde: Long, hasta: Long): Flow<List<Actividad>> =
        actividades.observarRango(desde, hasta)

    suspend fun actividad(id: Long): Actividad? = actividades.porId(id)

    suspend fun actividadesDelDiaAhora(fecha: Long): List<Actividad> =
        actividades.delDiaAhora(fecha)

    fun observarCitasDeCliente(clienteId: Long): Flow<List<Cita>> =
        citas.observarDeCliente(clienteId)

    /**
     * Citas de hoy o de días anteriores que siguen sin marcarse (en «Pendiente»).
     * Es lo que se avisa en el recordatorio diario: las que ya están en
     * «Pendiente de pago» no cuentan, porque eso ya se decidió en su momento.
     */
    suspend fun citasPendientesSinMarcar(hoy: Long = hoyEpoch()): List<Cita> =
        citas.pendientesSinMarcarHasta(hoy)

    fun observarIngresosRapidos(desde: Long, hasta: Long): Flow<List<IngresoRapido>> =
        ingresos.observarRango(desde, hasta)

    fun observarGastos(desde: Long, hasta: Long): Flow<List<Gasto>> = gastos.observarRango(desde, hasta)

    suspend fun ingresoRapido(id: Long): IngresoRapido? = ingresos.porId(id)

    suspend fun gasto(id: Long): Gasto? = gastos.porId(id)

    // ------------------------------------------------------------------
    // Clientes y servicios
    // ------------------------------------------------------------------

    suspend fun guardarCliente(cliente: Cliente): Long =
        if (cliente.id == 0L) clientes.insertar(cliente) else {
            clientes.actualizar(cliente)
            cliente.id
        }

    suspend fun borrarCliente(cliente: Cliente) {
        // Las citas se conservan: solo se quedan sin cliente asignado.
        citas.desvincularCliente(cliente.id)
        clientes.borrar(cliente)
    }

    suspend fun guardarServicio(servicio: Servicio): Long =
        if (servicio.id == 0L) servicios.insertar(servicio) else {
            servicios.actualizar(servicio)
            servicio.id
        }

    suspend fun serviciosActivos(): List<Servicio> = servicios.activosAhora()

    suspend fun clientesAhora(): List<Cliente> = clientes.todosAhora()

    suspend fun serviciosTodosAhora(): List<Servicio> = servicios.todosAhora()

    suspend fun citasTodasAhora(): List<Cita> = citas.todasAhora()

    suspend fun actividadesTodasAhora(): List<Actividad> = actividades.todasAhora()

    suspend fun ingresosRapidosTodosAhora(): List<IngresoRapido> = ingresos.todosAhora()

    suspend fun gastosTodosAhora(): List<Gasto> = gastos.todosAhora()

    suspend fun borrarServicio(servicio: Servicio) = servicios.borrar(servicio)

    // ------------------------------------------------------------------
    // Citas
    // ------------------------------------------------------------------

    /**
     * Guarda una cita con sus servicios. Si no se pasan líneas, se conservan
     * las que ya tuviera; si tampoco tiene, se crea una a partir del resumen de
     * la propia cita (así siguen funcionando las importaciones antiguas).
     */
    suspend fun guardarCitaSuelta(
        cita: Cita,
        lineas: List<CitaServicio> = emptyList(),
    ): Long = db.withTransaction {
        val id = if (cita.id == 0L) {
            citas.insertar(cita)
        } else {
            citas.actualizar(cita)
            cita.id
        }
        val actuales = citasServicios.deCita(id)
        val finales = lineas
            .ifEmpty { actuales }
            .ifEmpty { lineasDeRespaldo(cita, id) }
            .filter { it.nombre.isNotBlank() }
        citasServicios.borrarDeCita(id)
        if (finales.isNotEmpty()) {
            citasServicios.insertarTodas(lineasParaCita(finales, id))
        }
        id
    }

    private fun lineasDeRespaldo(cita: Cita, citaId: Long = cita.id): List<CitaServicio> =
        cita.tituloServicio.takeIf { it.isNotBlank() }?.let { nombre ->
            listOf(
                CitaServicio(
                    citaId = citaId,
                    servicioId = cita.servicioId,
                    nombre = nombre,
                    precioCentimos = cita.importePrevistoCentimos,
                    duracionMinutos = cita.duracionMinutos,
                    orden = 0,
                )
            )
        } ?: emptyList()

    private fun lineasParaCita(lineas: List<CitaServicio>, citaId: Long): List<CitaServicio> =
        lineas.mapIndexed { indice, linea ->
            linea.copy(
                id = 0,
                citaId = citaId,
                nombre = linea.nombre.trim(),
                precioCentimos = linea.precioCentimos.coerceAtLeast(0),
                duracionMinutos = linea.duracionMinutos.coerceIn(5, 600),
                orden = indice,
            )
        }

    private fun lineasParaSerie(lineas: List<CitaServicio>, serieId: Long): List<SerieServicio> =
        lineas.mapIndexed { indice, linea ->
            SerieServicio(
                serieId = serieId,
                servicioId = linea.servicioId,
                nombre = linea.nombre.trim(),
                precioCentimos = linea.precioCentimos.coerceAtLeast(0),
                duracionMinutos = linea.duracionMinutos.coerceIn(5, 600),
                orden = indice,
            )
        }

    /**
     * Marca una cita como recordada por WhatsApp. Se guarda el momento para que
     * la marca sobreviva al cierre de la app. Pasar null deshace la marca.
     */
    suspend fun marcarRecordatorio(cita: Cita, enviadoEn: Long? = System.currentTimeMillis()) {
        citas.actualizarRecordatorio(cita.id, enviadoEn)
    }

    /** Guarda el teléfono corregido de una clienta sin tocar el resto de su ficha. */
    suspend fun guardarTelefono(cliente: Cliente, telefono: String) {
        clientes.actualizarTelefono(cliente.id, telefono)
    }

    suspend fun guardarActividad(actividad: Actividad): Long =
        if (actividad.id == 0L) actividades.insertar(actividad) else {
            actividades.actualizar(actividad)
            actividad.id
        }

    suspend fun borrarActividad(actividad: Actividad) = actividades.borrar(actividad)

    /**
     * Crea una cita repetida: guarda la regla y genera de una vez las
     * ocurrencias dentro del horizonte indicado, para que se vean ya en la agenda.
     */
    suspend fun crearSerie(
        clienteId: Long?,
        servicioId: Long?,
        tituloServicio: String,
        duracionMinutos: Int,
        horaMinutos: Int,
        importeCentimos: Int,
        ubicacion: String?,
        enCasa: Boolean,
        notas: String?,
        primerDia: Long,
        intervaloDias: Int,
        ocurrencias: Int,
        lineas: List<CitaServicio> = emptyList(),
    ): Long = db.withTransaction {
        val lineasFinales = lineas
            .ifEmpty {
                listOf(
                    CitaServicio(
                        citaId = 0,
                        servicioId = servicioId,
                        nombre = tituloServicio,
                        precioCentimos = importeCentimos,
                        duracionMinutos = duracionMinutos,
                        orden = 0,
                    )
                )
            }
            .filter { it.nombre.isNotBlank() }
        val resumen = resumenDeServicios(lineasFinales.map { it.nombre })
            .ifBlank { tituloServicio }
        val duracionTotal = if (lineasFinales.isEmpty()) {
            duracionMinutos
        } else {
            lineasFinales.sumOf { it.duracionMinutos }
        }
        val importeTotal = if (lineasFinales.isEmpty()) {
            importeCentimos
        } else {
            lineasFinales.sumOf { it.precioCentimos }
        }
        val servicioPrincipal = lineasFinales.firstOrNull()?.servicioId ?: servicioId

        val serieId = series.insertar(
            SerieRecurrente(
                clienteId = clienteId,
                servicioId = servicioPrincipal,
                tituloServicio = resumen,
                intervaloDias = intervaloDias,
                duracionMinutos = duracionTotal,
                horaMinutos = horaMinutos,
                importeCentimos = importeTotal,
                ubicacion = ubicacion,
                enCasa = enCasa,
                notas = notas,
            )
        )
        if (lineasFinales.isNotEmpty()) {
            seriesServicios.insertarTodas(lineasParaSerie(lineasFinales, serieId))
        }

        val nuevas = (0 until ocurrencias).map { indice ->
            Cita(
                clienteId = clienteId,
                servicioId = servicioPrincipal,
                tituloServicio = resumen,
                fecha = primerDia + indice.toLong() * intervaloDias,
                horaMinutos = horaMinutos,
                duracionMinutos = duracionTotal,
                importePrevistoCentimos = importeTotal,
                ubicacion = ubicacion,
                enCasa = enCasa,
                serieId = serieId,
                posicionSerie = indice,
                notas = notas,
            )
        }
        val ids = citas.insertarTodas(nuevas)
        ids.forEach { id ->
            if (lineasFinales.isNotEmpty()) {
                citasServicios.insertarTodas(lineasParaCita(lineasFinales, id))
            }
        }
        serieId
    }

    suspend fun editarCita(
        editada: Cita,
        lineas: List<CitaServicio> = emptyList(),
        modo: ModoEdicionSerie,
    ) {
        db.withTransaction {
            val original = citas.porId(editada.id) ?: return@withTransaction
            val lineasOriginales = citasServicios.deCita(original.id)
            val lineasFinales = lineas
                .ifEmpty { lineasOriginales }
                .ifEmpty { lineasDeRespaldo(editada, editada.id) }
                .filter { it.nombre.isNotBlank() }

            val cambiaHorario = editada.fecha != original.fecha ||
                editada.horaMinutos != original.horaMinutos
            // Si cambia la clienta, el recordatorio que se envió ya no corresponde
            // a la persona que viene a la cita.
            val reiniciarRecordatorio = cambiaHorario || editada.clienteId != original.clienteId

            val conLineas = if (lineasFinales.isEmpty()) {
                editada
            } else {
                editada.copy(
                    servicioId = lineasFinales.first().servicioId,
                    tituloServicio = resumenDeServicios(lineasFinales.map { it.nombre }),
                    duracionMinutos = lineasFinales.sumOf { it.duracionMinutos },
                    importePrevistoCentimos = lineasFinales.sumOf { it.precioCentimos },
                )
            }

            // Una cita suelta, o un cambio que solo afecta a esta: se separa de la serie.
            if (original.serieId == null || modo == ModoEdicionSerie.SOLO_ESTA) {
                citas.actualizar(
                    conLineas.copy(
                        serieId = null,
                        posicionSerie = 0,
                        // Si se mueve la cita, el recordatorio de la fecha anterior
                        // ya no sirve y hay que volver a enviarlo.
                        recordatorioEnviadoEn = if (reiniciarRecordatorio) {
                            null
                        } else {
                            original.recordatorioEnviadoEn
                        },
                    )
                )
                citasServicios.borrarDeCita(conLineas.id)
                if (lineasFinales.isNotEmpty()) {
                    citasServicios.insertarTodas(lineasParaCita(lineasFinales, conLineas.id))
                }
                return@withTransaction
            }

            val serieId = original.serieId
            val deLaSerie = citas.porSerie(serieId)

            if (modo == ModoEdicionSerie.ESTA_Y_SIGUIENTES) {
                val serie = series.porId(serieId) ?: return@withTransaction
                val posteriores = deLaSerie.filter { it.posicionSerie >= original.posicionSerie }
                posteriores.forEach { citasServicios.borrarDeCita(it.id) }
                posteriores.forEach { citas.borrar(it) }
                series.actualizar(
                    serie.copy(
                        clienteId = conLineas.clienteId,
                        servicioId = conLineas.servicioId,
                        tituloServicio = conLineas.tituloServicio,
                        duracionMinutos = conLineas.duracionMinutos,
                        horaMinutos = conLineas.horaMinutos,
                        importeCentimos = conLineas.importePrevistoCentimos,
                        ubicacion = conLineas.ubicacion,
                        enCasa = conLineas.enCasa,
                        notas = conLineas.notas,
                    )
                )
                seriesServicios.borrarDeSerie(serieId)
                if (lineasFinales.isNotEmpty()) {
                    seriesServicios.insertarTodas(lineasParaSerie(lineasFinales, serieId))
                }
                val intervalo = serie.intervaloDias
                val regeneradas = posteriores.indices.map { indice ->
                    conLineas.copy(
                        id = 0,
                        fecha = conLineas.fecha + indice.toLong() * intervalo,
                        posicionSerie = original.posicionSerie + indice,
                        estado = EstadoCita.PENDIENTE_REALIZAR,
                        importeCobradoCentimos = null,
                        metodoPago = null,
                        // Son citas nuevas en el calendario: sus recordatorios
                        // vuelven a quedar pendientes.
                        recordatorioEnviadoEn = null,
                    )
                }
                val ids = if (regeneradas.isNotEmpty()) citas.insertarTodas(regeneradas) else emptyList()
                ids.forEach { id ->
                    if (lineasFinales.isNotEmpty()) {
                        citasServicios.insertarTodas(lineasParaCita(lineasFinales, id))
                    }
                }
                return@withTransaction
            }

            // TODA_LA_SERIE: se actualizan los datos de todas las ocurrencias futuras
            // y se desplazan sus fechas si ha cambiado el día o la hora.
            val deltaDias = conLineas.fecha - original.fecha
            val deltaMinutos = conLineas.horaMinutos - original.horaMinutos
            val hoy = hoyEpoch()

            deLaSerie.forEach { ocurrencia ->
                val esHistorica = ocurrencia.estado.esFinal && ocurrencia.fecha < hoy
                if (esHistorica) return@forEach

                var nueva = ocurrencia.copy(
                    clienteId = conLineas.clienteId,
                    servicioId = conLineas.servicioId,
                    tituloServicio = conLineas.tituloServicio,
                    duracionMinutos = conLineas.duracionMinutos,
                    importePrevistoCentimos = conLineas.importePrevistoCentimos,
                    ubicacion = conLineas.ubicacion,
                    enCasa = conLineas.enCasa,
                    notas = conLineas.notas,
                    recordatorioEnviadoEn = if (reiniciarRecordatorio) {
                        null
                    } else {
                        ocurrencia.recordatorioEnviadoEn
                    },
                )
                if (cambiaHorario) {
                    nueva = nueva.copy(
                        fecha = ocurrencia.fecha + deltaDias,
                        horaMinutos = (ocurrencia.horaMinutos + deltaMinutos).coerceIn(0, 1439),
                    )
                }
                citas.actualizar(nueva)
                citasServicios.borrarDeCita(ocurrencia.id)
                if (lineasFinales.isNotEmpty()) {
                    citasServicios.insertarTodas(lineasParaCita(lineasFinales, ocurrencia.id))
                }
            }

            series.porId(serieId)?.let { serie ->
                series.actualizar(
                    serie.copy(
                        clienteId = conLineas.clienteId,
                        servicioId = conLineas.servicioId,
                        tituloServicio = conLineas.tituloServicio,
                        duracionMinutos = conLineas.duracionMinutos,
                        horaMinutos = conLineas.horaMinutos,
                        importeCentimos = conLineas.importePrevistoCentimos,
                        ubicacion = conLineas.ubicacion,
                        enCasa = conLineas.enCasa,
                        notas = conLineas.notas,
                    )
                )
                seriesServicios.borrarDeSerie(serieId)
                if (lineasFinales.isNotEmpty()) {
                    seriesServicios.insertarTodas(lineasParaSerie(lineasFinales, serieId))
                }
            }
        }
    }

    suspend fun borrarCita(cita: Cita, modo: ModoBorradoSerie = ModoBorradoSerie.SOLO_ESTA) {
        db.withTransaction {
            val serieId = cita.serieId
            if (serieId == null) {
                citasServicios.borrarDeCita(cita.id)
                citas.borrar(cita)
                return@withTransaction
            }
            when (modo) {
                ModoBorradoSerie.SOLO_ESTA -> {
                    citasServicios.borrarDeCita(cita.id)
                    citas.borrar(cita)
                }
                ModoBorradoSerie.ESTA_Y_SIGUIENTES -> {
                    citasServicios.borrarDeSerieDesde(serieId, cita.fecha, cita.horaMinutos)
                    citas.borrarSerieDesde(serieId, cita.fecha, cita.horaMinutos)
                }
                ModoBorradoSerie.TODA_LA_SERIE -> {
                    citasServicios.borrarDeSerie(serieId)
                    citas.borrarTodaLaSerie(serieId)
                    series.desactivar(serieId)
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Cambios de estado de una cita
    // ------------------------------------------------------------------

    suspend fun marcarPagada(cita: Cita, importeCentimos: Int, metodo: MetodoPago) {
        citas.actualizar(
            cita.copy(
                estado = EstadoCita.PAGADO,
                importeCobradoCentimos = importeCentimos,
                metodoPago = metodo,
            )
        )
    }

    suspend fun marcarPendienteDePago(cita: Cita, importePrevistoCentimos: Int) {
        citas.actualizar(
            cita.copy(
                estado = EstadoCita.PENDIENTE_PAGO,
                importePrevistoCentimos = importePrevistoCentimos,
                importeCobradoCentimos = null,
                metodoPago = null,
            )
        )
    }

    suspend fun cancelar(cita: Cita) {
        citas.actualizar(
            cita.copy(
                estado = EstadoCita.CANCELADO,
                importeCobradoCentimos = null,
                metodoPago = null,
            )
        )
    }

    suspend fun reabrir(cita: Cita) {
        citas.actualizar(
            cita.copy(
                estado = EstadoCita.PENDIENTE_REALIZAR,
                importeCobradoCentimos = null,
                metodoPago = null,
            )
        )
    }

    // ------------------------------------------------------------------
    // Ingresos rápidos y gastos
    // ------------------------------------------------------------------

    suspend fun guardarIngresoRapido(ingreso: IngresoRapido): Long =
        if (ingreso.id == 0L) ingresos.insertar(ingreso) else {
            ingresos.actualizar(ingreso)
            ingreso.id
        }

    suspend fun borrarIngresoRapido(ingreso: IngresoRapido) = ingresos.borrar(ingreso)

    suspend fun guardarGasto(gasto: Gasto): Long =
        if (gasto.id == 0L) gastos.insertar(gasto) else {
            gastos.actualizar(gasto)
            gasto.id
        }

    suspend fun borrarGasto(gasto: Gasto) = gastos.borrar(gasto)

    // ------------------------------------------------------------------
    // Ajustes
    // ------------------------------------------------------------------

    suspend fun horaDelAviso(): Int {
        val guardado = ajustes.porClave(CLAVE_HORA_AVISO)?.valor?.toIntOrNull()
        return guardado ?: HORA_AVISO_POR_DEFECTO
    }

    fun observarHoraDelAviso(): Flow<Int> = ajustes.observar(CLAVE_HORA_AVISO)
        .map { ajuste -> ajuste?.valor?.toIntOrNull() ?: HORA_AVISO_POR_DEFECTO }

    suspend fun guardarHoraDelAviso(minutos: Int) =
        ajustes.guardar(Ajuste(CLAVE_HORA_AVISO, minutos.toString()))

    /** Hora del aviso de las citas de mañana. Es independiente del aviso diario. */
    suspend fun horaDeRecordatorios(): Int {
        val guardado = ajustes.porClave(CLAVE_HORA_RECORDATORIOS)?.valor?.toIntOrNull()
        return guardado ?: HORA_RECORDATORIOS_POR_DEFECTO
    }

    fun observarHoraDeRecordatorios(): Flow<Int> =
        ajustes.observar(CLAVE_HORA_RECORDATORIOS)
            .map { ajuste ->
                ajuste?.valor?.toIntOrNull() ?: HORA_RECORDATORIOS_POR_DEFECTO
            }

    suspend fun guardarHoraDeRecordatorios(minutos: Int) =
        ajustes.guardar(Ajuste(CLAVE_HORA_RECORDATORIOS, minutos.toString()))

    // ------------------------------------------------------------------
    // Copia diaria en Google Drive
    // ------------------------------------------------------------------

    /** Si el usuario tiene activada la copia automática. */
    suspend fun copiaActiva(): Boolean =
        ajustes.porClave(CLAVE_COPIA_ACTIVA)?.valor == "1"

    fun observarCopiaActiva(): Flow<Boolean> =
        ajustes.observar(CLAVE_COPIA_ACTIVA).map { it?.valor == "1" }

    /** Carpeta de Drive elegida (su dirección interna), o null si no hay ninguna. */
    suspend fun carpetaDeCopia(): String? =
        ajustes.porClave(CLAVE_COPIA_CARPETA)?.valor?.takeIf { it.isNotBlank() }

    fun observarCarpetaDeCopia(): Flow<String?> = ajustes.observar(CLAVE_COPIA_CARPETA)
        .map { ajuste -> ajuste?.valor?.takeIf { it.isNotBlank() } }

    /** Nombre de la carpeta elegida, tal y como se lo enseñamos al usuario. */
    fun observarNombreDeCarpeta(): Flow<String?> =
        ajustes.observar(CLAVE_COPIA_CARPETA_NOMBRE)
            .map { ajuste -> ajuste?.valor?.takeIf { it.isNotBlank() } }

    suspend fun guardarCarpetaDeCopia(uri: String, nombre: String?) {
        ajustes.guardar(Ajuste(CLAVE_COPIA_CARPETA, uri))
        ajustes.guardar(Ajuste(CLAVE_COPIA_CARPETA_NOMBRE, nombre.orEmpty()))
    }

    suspend fun guardarCopiaActiva(activa: Boolean) =
        ajustes.guardar(Ajuste(CLAVE_COPIA_ACTIVA, if (activa) "1" else "0"))

    /** Momento de la última copia hecha, en milisegundos. 0 si no hay ninguna. */
    suspend fun ultimaCopia(): Long =
        ajustes.porClave(CLAVE_COPIA_ULTIMA)?.valor?.toLongOrNull() ?: 0L

    fun observarUltimaCopia(): Flow<Long> = ajustes.observar(CLAVE_COPIA_ULTIMA)
        .map { ajuste -> ajuste?.valor?.toLongOrNull() ?: 0L }

    suspend fun marcarCopiaHecha() =
        ajustes.guardar(Ajuste(CLAVE_COPIA_ULTIMA, System.currentTimeMillis().toString()))

    /** Rellena el catálogo con servicios de ejemplo la primera vez que se abre la app. */
    suspend fun sembrarCatalogoSiEsNecesario() {
        if (servicios.contar() > 0) return
        CATALOGO_INICIAL.forEachIndexed { indice, inicial ->
            servicios.insertar(
                Servicio(
                    nombre = inicial.first,
                    precioCentimos = inicial.second,
                    duracionMinutos = inicial.third,
                    orden = indice,
                )
            )
        }
    }

    /**
     * Retira del catálogo el servicio de tratamiento capilar. Se hace una sola vez,
     * para no borrar nada si algún día se vuelve a añadir a mano.
     * Las citas que ya lo tenían conservan su nombre, porque se guarda una copia.
     */
    suspend fun retirarServicioTratamientoCapilar() {
        if (ajustes.porClave(CLAVE_LIMPIEZA_CATALOGO)?.valor == "1") return
        servicios.todosAhora()
            .filter { it.nombre.trim().equals(SERVICIO_RETIRADO, ignoreCase = true) }
            .forEach { servicios.borrar(it) }
        ajustes.guardar(Ajuste(CLAVE_LIMPIEZA_CATALOGO, "1"))
    }

    companion object {
        const val CLAVE_HORA_AVISO = "hora_aviso"
        const val HORA_AVISO_POR_DEFECTO = 21 * 60

        const val CLAVE_HORA_RECORDATORIOS = "hora_recordatorios"
        /** A las 18:00 de la víspera, con tiempo para cancelar o mover la cita. */
        const val HORA_RECORDATORIOS_POR_DEFECTO = 18 * 60

        private const val CLAVE_COPIA_ACTIVA = "copia_activa"
        private const val CLAVE_COPIA_CARPETA = "copia_carpeta"
        private const val CLAVE_COPIA_CARPETA_NOMBRE = "copia_carpeta_nombre"
        private const val CLAVE_COPIA_ULTIMA = "copia_ultima"

        private const val CLAVE_LIMPIEZA_CATALOGO = "limpieza_catalogo_1"
        private const val SERVICIO_RETIRADO = "Tratamiento capilar"

        /** Cuántas citas se generan de golpe al crear una cita repetida. */
        const val OCURRENCIAS_POR_DEFECTO = 20

        private val CATALOGO_INICIAL: List<Triple<String, Int, Int>> = listOf(
            Triple("Corte de pelo", 1500, 45),
            Triple("Corte y peinado", 1800, 60),
            Triple("Lavado y secado", 900, 30),
            Triple("Peinado", 1200, 45),
            Triple("Tinte", 3500, 90),
            Triple("Mechas", 4500, 120),
            Triple("Recogido", 2500, 60),
        )
    }
}
