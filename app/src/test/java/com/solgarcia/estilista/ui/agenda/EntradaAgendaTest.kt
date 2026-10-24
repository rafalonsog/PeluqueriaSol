package com.solgarcia.estilista.ui.agenda

import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.datos.Cita
import org.junit.Assert.assertEquals
import org.junit.Test

/** Comprueba el orden de la lista única de la agenda. */
class EntradaAgendaTest {

    private fun cita(id: Long, fecha: Long = 100, hora: Int = 600): Cita =
        Cita(
            id = id,
            tituloServicio = "Corte",
            fecha = fecha,
            horaMinutos = hora,
            duracionMinutos = 60,
        )

    private fun actividad(
        id: Long,
        fecha: Long = 100,
        hora: Int? = 600,
        todoElDia: Boolean = false,
    ): Actividad =
        Actividad(
            id = id,
            titulo = "Médico",
            fecha = fecha,
            todoElDia = todoElDia,
            horaMinutos = hora,
            duracionMinutos = if (todoElDia) null else 60,
        )

    @Test
    fun `lo de todo el dia va primero`() {
        val entradas = entradasDe(
            citas = listOf(cita(id = 1, hora = 540)),
            actividades = listOf(actividad(id = 2, hora = null, todoElDia = true)),
        )

        assertEquals(listOf("actividad-2", "cita-1"), entradas.map { it.clave })
    }

    @Test
    fun `despues se ordena por hora`() {
        val entradas = entradasDe(
            citas = listOf(cita(id = 1, hora = 720)),
            actividades = listOf(actividad(id = 2, hora = 600)),
        )

        assertEquals(listOf("actividad-2", "cita-1"), entradas.map { it.clave })
    }

    @Test
    fun `a la misma hora primero la cita de trabajo`() {
        val entradas = entradasDe(
            citas = listOf(cita(id = 1, hora = 600)),
            actividades = listOf(actividad(id = 2, hora = 600)),
        )

        assertEquals(listOf("cita-1", "actividad-2"), entradas.map { it.clave })
    }

    @Test
    fun `los dias se ordenan por fecha`() {
        val entradas = entradasDe(
            citas = listOf(cita(id = 1, fecha = 200)),
            actividades = listOf(actividad(id = 2, fecha = 100)),
        )

        assertEquals(listOf("actividad-2", "cita-1"), entradas.map { it.clave })
    }
}
