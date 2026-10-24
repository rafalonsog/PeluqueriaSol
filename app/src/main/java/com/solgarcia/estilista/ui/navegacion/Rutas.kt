package com.solgarcia.estilista.ui.navegacion

/** Direcciones de las pantallas de la aplicación. */
object Rutas {
    const val AGENDA = "agenda"
    const val SEMANA = "semana"
    const val MES = "mes"
    const val CLIENTES = "clientes"
    const val SERVICIOS = "servicios"
    const val INGRESOS = "ingresos"
    const val GASTOS = "gastos"
    const val INFORMES = "informes"
    const val AJUSTES = "ajustes"

    const val EDITOR_CITA = "editor_cita?citaId={citaId}&fecha={fecha}&hora={hora}"
    fun editorCita(citaId: Long = -1L, fecha: Long = -1L, hora: Int = -1): String =
        "editor_cita?citaId=$citaId&fecha=$fecha&hora=$hora"

    const val EDITOR_ACTIVIDAD = "editor_actividad?actividadId={actividadId}&fecha={fecha}"
    fun editorActividad(actividadId: Long = -1L, fecha: Long = -1L): String =
        "editor_actividad?actividadId=$actividadId&fecha=$fecha"

    const val EDITOR_CLIENTE = "editor_cliente?clienteId={clienteId}"
    fun editorCliente(clienteId: Long = -1L): String = "editor_cliente?clienteId=$clienteId"

    /** Clave con la que el editor de clientes devuelve el id del cliente recién creado. */
    const val CLAVE_CLIENTE_CREADO = "cliente_creado"

    /** Valor que indica que no hay ningún cliente nuevo que seleccionar. */
    const val SIN_CLIENTE = -1L
}

/** Las cinco secciones que aparecen en la barra inferior. */
enum class SeccionPrincipal(
    val ruta: String,
    val etiqueta: String,
) {
    AGENDA(Rutas.AGENDA, "Agenda"),
    CLIENTES(Rutas.CLIENTES, "Clientes"),
    INGRESOS(Rutas.INGRESOS, "Ingresos"),
    GASTOS(Rutas.GASTOS, "Gastos"),
    INFORMES(Rutas.INFORMES, "Informes"),
}

/** Rutas que llevan directamente a una sección de la barra inferior. */
private val RUTAS_DE_SECCION: Set<String> = SeccionPrincipal.entries.map { it.ruta }.toSet()

fun esRutaDeSeccion(ruta: String): Boolean = ruta in RUTAS_DE_SECCION

/** Secciones que se consideran dentro de "Agenda" al marcar la barra inferior. */
fun seccionDe(ruta: String?): SeccionPrincipal? = when {
    ruta == null -> null
    ruta.startsWith(Rutas.AGENDA) || ruta.startsWith(Rutas.SEMANA) || ruta.startsWith(Rutas.MES) ->
        SeccionPrincipal.AGENDA
    ruta.startsWith(Rutas.CLIENTES) -> SeccionPrincipal.CLIENTES
    ruta.startsWith(Rutas.INGRESOS) -> SeccionPrincipal.INGRESOS
    ruta.startsWith(Rutas.GASTOS) -> SeccionPrincipal.GASTOS
    ruta.startsWith(Rutas.INFORMES) -> SeccionPrincipal.INFORMES
    else -> null
}
