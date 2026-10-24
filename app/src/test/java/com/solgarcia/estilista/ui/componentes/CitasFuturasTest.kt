package com.solgarcia.estilista.ui.componentes

import com.solgarcia.estilista.datos.Cita
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CitasFuturasTest {

    private fun cita(fecha: Long, hora: Int) = Cita(
        tituloServicio = "Corte",
        fecha = fecha,
        horaMinutos = hora,
        duracionMinutos = 45,
    )

    @Test
    fun `una cita de otro dia posterior esta en el futuro`() {
        assertTrue(citaEnFuturo(cita(fecha = 10, hora = 600), hoy = 9, minutos = 1200))
    }

    @Test
    fun `una cita de hoy avisa hasta que empieza`() {
        assertTrue(citaEnFuturo(cita(fecha = 10, hora = 600), hoy = 10, minutos = 599))
        assertFalse(citaEnFuturo(cita(fecha = 10, hora = 600), hoy = 10, minutos = 600))
        assertFalse(citaEnFuturo(cita(fecha = 10, hora = 600), hoy = 10, minutos = 601))
    }

    @Test
    fun `una cita de ayer ya no esta en el futuro`() {
        assertFalse(citaEnFuturo(cita(fecha = 9, hora = 1200), hoy = 10, minutos = 0))
    }
}
