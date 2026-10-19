package com.solgarcia.estilista.datos

import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.util.hoyEpoch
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
    private val series = db.serieDao()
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

    suspend fun ingresosRapidosTodosAhora(): List<IngresoRapido> = ingresos.todosAhora()

    suspend fun gastosTodosAhora(): List<Gasto> = gastos.todosAhora()

    suspend fun borrarServicio(servicio: Servicio) = servicios.borrar(servicio)

    // ------------------------------------------------------------------
    // Citas
    // ------------------------------------------------------------------

    suspend fun guardarCitaSuelta(cita: Cita): Long =
        if (cita.id == 0L) citas.insertar(cita) else {
            citas.actualizar(cita)
            cita.id
        }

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
    ): Long {
        val serieId = series.insertar(
            SerieRecurrente(
                clienteId = clienteId,
                servicioId = servicioId,
                tituloServicio = tituloServicio,
                intervaloDias = intervaloDias,
                duracionMinutos = duracionMinutos,
                horaMinutos = horaMinutos,
                importeCentimos = importeCentimos,
                ubicacion = ubicacion,
                enCasa = enCasa,
                notas = notas,
            )
        )
        val nuevas = (0 until ocurrencias).map { indice ->
            Cita(
                clienteId = clienteId,
                servicioId = servicioId,
                tituloServicio = tituloServicio,
                fecha = primerDia + indice.toLong() * intervaloDias,
                horaMinutos = horaMinutos,
                duracionMinutos = duracionMinutos,
                importePrevistoCentimos = importeCentimos,
                ubicacion = ubicacion,
                enCasa = enCasa,
                serieId = serieId,
                posicionSerie = indice,
                notas = notas,
            )
        }
        citas.insertarTodas(nuevas)
        return serieId
    }

    suspend fun editarCita(editada: Cita, modo: ModoEdicionSerie) {
        val original = citas.porId(editada.id) ?: return

        // Una cita suelta, o un cambio que solo afecta a esta: se separa de la serie.
        if (original.serieId == null || modo == ModoEdicionSerie.SOLO_ESTA) {
            citas.actualizar(editada.copy(serieId = null, posicionSerie = 0))
            return
        }

        val serieId = original.serieId
        val deLaSerie = citas.porSerie(serieId)

        if (modo == ModoEdicionSerie.ESTA_Y_SIGUIENTES) {
            val posteriores = deLaSerie.filter { it.posicionSerie >= original.posicionSerie }
            posteriores.forEach { citas.borrar(it) }
            val serie = series.porId(serieId)
            series.actualizar(
                (serie ?: return).copy(
                    clienteId = editada.clienteId,
                    servicioId = editada.servicioId,
                    tituloServicio = editada.tituloServicio,
                    duracionMinutos = editada.duracionMinutos,
                    horaMinutos = editada.horaMinutos,
                    importeCentimos = editada.importePrevistoCentimos,
                    ubicacion = editada.ubicacion,
                    enCasa = editada.enCasa,
                    notas = editada.notas,
                )
            )
            val intervalo = serie.intervaloDias
            val regeneradas = posteriores.indices.map { indice ->
                editada.copy(
                    id = 0,
                    fecha = editada.fecha + indice.toLong() * intervalo,
                    posicionSerie = original.posicionSerie + indice,
                    estado = EstadoCita.PENDIENTE_REALIZAR,
                    importeCobradoCentimos = null,
                    metodoPago = null,
                )
            }
            if (regeneradas.isNotEmpty()) citas.insertarTodas(regeneradas)
            return
        }

        // TODA_LA_SERIE: se actualizan los datos de todas las ocurrencias futuras
        // y se desplazan sus fechas si ha cambiado el día o la hora.
        val deltaDias = editada.fecha - original.fecha
        val deltaMinutos = editada.horaMinutos - original.horaMinutos
        val hoy = hoyEpoch()

        deLaSerie.forEach { ocurrencia ->
            val esHistorica = ocurrencia.estado.esFinal && ocurrencia.fecha < hoy
            if (esHistorica) return@forEach

            var nueva = ocurrencia.copy(
                clienteId = editada.clienteId,
                servicioId = editada.servicioId,
                tituloServicio = editada.tituloServicio,
                duracionMinutos = editada.duracionMinutos,
                importePrevistoCentimos = editada.importePrevistoCentimos,
                ubicacion = editada.ubicacion,
                enCasa = editada.enCasa,
                notas = editada.notas,
            )
            if (ocurrencia.id != original.id || editada.fecha != original.fecha) {
                nueva = nueva.copy(
                    fecha = ocurrencia.fecha + deltaDias,
                    horaMinutos = (ocurrencia.horaMinutos + deltaMinutos).coerceIn(0, 1439),
                )
            }
            citas.actualizar(nueva)
        }

        series.porId(serieId)?.let { serie ->
            series.actualizar(
                serie.copy(
                    clienteId = editada.clienteId,
                    servicioId = editada.servicioId,
                    tituloServicio = editada.tituloServicio,
                    duracionMinutos = editada.duracionMinutos,
                    horaMinutos = editada.horaMinutos,
                    importeCentimos = editada.importePrevistoCentimos,
                    ubicacion = editada.ubicacion,
                    enCasa = editada.enCasa,
                    notas = editada.notas,
                )
            )
        }
    }

    suspend fun borrarCita(cita: Cita, modo: ModoBorradoSerie = ModoBorradoSerie.SOLO_ESTA) {
        val serieId = cita.serieId
        if (serieId == null) {
            citas.borrar(cita)
            return
        }
        when (modo) {
            ModoBorradoSerie.SOLO_ESTA -> citas.borrar(cita)
            ModoBorradoSerie.ESTA_Y_SIGUIENTES ->
                citas.borrarSerieDesde(serieId, cita.fecha, cita.horaMinutos)
            ModoBorradoSerie.TODA_LA_SERIE -> {
                citas.borrarTodaLaSerie(serieId)
                series.desactivar(serieId)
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
