package com.solgarcia.estilista.ui.agenda

import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.datos.Cita

/**
 * Una entrada de la agenda: o una cita de trabajo o una actividad personal.
 * Sirve para pintar las dos cosas en una sola lista ordenada por hora.
 */
sealed interface EntradaAgenda {

    val fecha: Long
    val horaMinutos: Int?
    val clave: String

    data class Trabajo(val cita: Cita) : EntradaAgenda {
        override val fecha: Long get() = cita.fecha
        override val horaMinutos: Int get() = cita.horaMinutos
        override val clave: String get() = "cita-${cita.id}"
    }

    data class Personal(val actividad: Actividad) : EntradaAgenda {
        override val fecha: Long get() = actividad.fecha
        override val horaMinutos: Int? get() =
            if (actividad.todoElDia) null else actividad.horaMinutos
        override val clave: String get() = "actividad-${actividad.id}"
    }
}

/**
 * Junta citas y actividades y las ordena como un calendario: primero lo de
 * todo el día y después por hora. Si coinciden, primero la cita de trabajo.
 */
fun entradasDe(
    citas: List<Cita>,
    actividades: List<Actividad>,
): List<EntradaAgenda> =
    (citas.map { EntradaAgenda.Trabajo(it) } + actividades.map { EntradaAgenda.Personal(it) })
        .sortedWith(
            compareBy<EntradaAgenda>(
                { it.fecha },
                { it.horaMinutos ?: -1 },
                { if (it is EntradaAgenda.Trabajo) 0 else 1 },
            )
        )
