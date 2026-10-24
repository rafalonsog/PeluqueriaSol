package com.solgarcia.estilista.datos

import com.solgarcia.estilista.modelo.EstadoCita
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comprueba qué entradas se consideran solapadas al guardar. */
class SolapesTest {

    private fun cita(
        id: Long,
        hora: Int = 600,
        duracion: Int = 60,
        estado: EstadoCita = EstadoCita.PENDIENTE_REALIZAR,
    ): Cita = Cita(
        id = id,
        tituloServicio = "Corte",
        fecha = 100,
        horaMinutos = hora,
        duracionMinutos = duracion,
        estado = estado,
    )

    private fun actividad(
        id: Long,
        hora: Int? = 600,
        duracion: Int? = 60,
        todoElDia: Boolean = false,
    ): Actividad = Actividad(
        id = id,
        titulo = "Médico",
        fecha = 100,
        todoElDia = todoElDia,
        horaMinutos = hora,
        duracionMinutos = duracion,
    )

    @Test
    fun `detecta solapes con citas y actividades`() {
        val solapes = solapesDe(
            inicioMinutos = 600,
            finMinutos = 660,
            citasDelDia = listOf(cita(id = 1, hora = 630)),
            actividadesDelDia = listOf(actividad(id = 2, hora = 570)),
        )

        assertEquals(listOf(TipoSolape.ACTIVIDAD, TipoSolape.CITA), solapes.map { it.tipo })
    }

    @Test
    fun `no avisa si una entrada empieza justo al acabar la otra`() {
        val solapes = solapesDe(
            inicioMinutos = 600,
            finMinutos = 660,
            citasDelDia = listOf(cita(id = 1, hora = 660)),
            actividadesDelDia = emptyList(),
        )

        assertTrue(solapes.isEmpty())
    }

    @Test
    fun `las citas canceladas no cuentan`() {
        val solapes = solapesDe(
            inicioMinutos = 600,
            finMinutos = 660,
            citasDelDia = listOf(cita(id = 1, estado = EstadoCita.CANCELADO)),
            actividadesDelDia = emptyList(),
        )

        assertTrue(solapes.isEmpty())
    }

    @Test
    fun `al editar no se avisa de la propia entrada`() {
        val solapes = solapesDe(
            inicioMinutos = 600,
            finMinutos = 660,
            citasDelDia = listOf(cita(id = 7)),
            actividadesDelDia = listOf(actividad(id = 8)),
            citaExcluida = 7,
            actividadExcluida = 8,
        )

        assertTrue(solapes.isEmpty())
    }

    @Test
    fun `una actividad de todo el dia se solapa con cualquier hora y va primero`() {
        val solapes = solapesDe(
            inicioMinutos = 600,
            finMinutos = 660,
            citasDelDia = listOf(cita(id = 1, hora = 630)),
            actividadesDelDia = listOf(actividad(id = 2, hora = null, todoElDia = true)),
        )

        assertEquals(listOf("Médico", "Corte"), solapes.map { it.titulo })
        assertTrue(solapes.first().todoElDia)
    }
}
