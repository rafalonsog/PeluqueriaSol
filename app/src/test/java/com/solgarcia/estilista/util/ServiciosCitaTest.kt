package com.solgarcia.estilista.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ServiciosCitaTest {

    @Test
    fun `el resumen de un servicio es su nombre`() {
        assertEquals("Corte", resumenDeServicios(listOf("Corte")))
    }

    @Test
    fun `con dos servicios se ensenan los dos`() {
        assertEquals("Corte + Tinte", resumenDeServicios(listOf("Corte", "Tinte")))
    }

    @Test
    fun `con tres o mas se cuenta cuantos faltan`() {
        assertEquals(
            "Corte + 2 servicios",
            resumenDeServicios(listOf("Corte", "Tinte", "Peinado")),
        )
        assertEquals(
            "Corte + 3 servicios",
            resumenDeServicios(listOf("Corte", "Tinte", "Peinado", "Mechas")),
        )
    }

    @Test
    fun `los nombres vacios no cuentan`() {
        assertEquals("", resumenDeServicios(listOf("", "  ")))
        assertEquals("Corte", resumenDeServicios(listOf("", "Corte", " ")))
    }

    @Test
    fun `la duracion se escribe de forma legible`() {
        assertEquals("45 min", duracionLegible(45))
        assertEquals("1 h", duracionLegible(60))
        assertEquals("2 h 15 min", duracionLegible(135))
        assertEquals("0 min", duracionLegible(0))
    }
}
