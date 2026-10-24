package com.solgarcia.estilista.datos

import com.solgarcia.estilista.modelo.EstadoCita

/** De qué tipo es una entrada que se cruza con la que se está guardando. */
enum class TipoSolape(val etiqueta: String) {
    CITA("Cita"),
    ACTIVIDAD("Actividad"),
}

/**
 * Una entrada de la agenda que ocupa parte del mismo tiempo que la que se
 * está creando o editando.
 */
data class Solape(
    val tipo: TipoSolape,
    val titulo: String,
    val todoElDia: Boolean,
    val inicioMinutos: Int,
    val finMinutos: Int,
)

/** Los minutos que ocupa una actividad: el día completo o su intervalo. */
fun intervaloDe(actividad: Actividad): Pair<Int, Int> =
    if (actividad.todoElDia) {
        0 to MINUTOS_DEL_DIA
    } else {
        val inicio = actividad.horaMinutos ?: 0
        inicio to inicio + (actividad.duracionMinutos ?: 60)
    }

/** Dos intervalos se cruzan si cada uno empieza antes de que acabe el otro. */
fun seSolapan(inicioA: Int, finA: Int, inicioB: Int, finB: Int): Boolean =
    inicioA < finB && inicioB < finA

/**
 * Busca las citas y actividades del día que se cruzan con el intervalo dado.
 *
 * Las citas canceladas no cuentan: ya no ocupan ese tiempo. Al editar, la
 * entrada original se excluye para no avisar de que se solapa consigo misma.
 * El resultado va ordenado como en la agenda: primero lo de todo el día.
 */
fun solapesDe(
    inicioMinutos: Int,
    finMinutos: Int,
    citasDelDia: List<Cita>,
    actividadesDelDia: List<Actividad>,
    citaExcluida: Long? = null,
    actividadExcluida: Long? = null,
): List<Solape> = buildList {
    citasDelDia.forEach { cita ->
        if (cita.id == citaExcluida || cita.estado == EstadoCita.CANCELADO) return@forEach
        val inicio = cita.horaMinutos
        val fin = inicio + cita.duracionMinutos
        if (seSolapan(inicioMinutos, finMinutos, inicio, fin)) {
            add(
                Solape(
                    tipo = TipoSolape.CITA,
                    titulo = cita.tituloServicio,
                    todoElDia = false,
                    inicioMinutos = inicio,
                    finMinutos = fin,
                )
            )
        }
    }

    actividadesDelDia.forEach { actividad ->
        if (actividad.id == actividadExcluida) return@forEach
        val (inicio, fin) = intervaloDe(actividad)
        if (seSolapan(inicioMinutos, finMinutos, inicio, fin)) {
            add(
                Solape(
                    tipo = TipoSolape.ACTIVIDAD,
                    titulo = actividad.titulo,
                    todoElDia = actividad.todoElDia,
                    inicioMinutos = inicio,
                    finMinutos = fin,
                )
            )
        }
    }
}.sortedWith(compareBy({ !it.todoElDia }, { it.inicioMinutos }, { it.tipo }))

private const val MINUTOS_DEL_DIA = 24 * 60
