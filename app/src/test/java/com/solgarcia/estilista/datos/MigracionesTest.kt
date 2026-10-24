package com.solgarcia.estilista.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprueba que las migraciones registradas forman una cadena completa desde la
 * versión 1 hasta la versión actual. Si alguien sube [VERSION_BD] y olvida
 * añadir la migración, este test falla antes de que la app pueda borrar datos.
 */
class MigracionesTest {

    @Test
    fun `las migraciones cubren todas las versiones sin huecos`() {
        val tramos = BaseDatos.MIGRACIONES
            .map { it.startVersion to it.endVersion }
            .sortedBy { it.first }

        assertTrue("No hay migraciones registradas", tramos.isNotEmpty())
        assertEquals(1, tramos.first().first)
        assertEquals(VERSION_BD, tramos.last().second)

        tramos.zipWithNext().forEach { (actual, siguiente) ->
            assertEquals(
                "Falta la migración de ${actual.second} a ${siguiente.first}",
                actual.second,
                siguiente.first,
            )
        }
    }

    @Test
    fun `cada version tiene una sola migracion de salida`() {
        val inicios = BaseDatos.MIGRACIONES.map { it.startVersion }
        assertEquals(inicios.size, inicios.toSet().size)
    }
}
