package com.solgarcia.estilista.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DireccionesTextoTest {

    @Test
    fun quitaPisoYPuertaDeUnaDireccion() {
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, 3ºB, Madrid"),
        )
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, 3º izq, Madrid"),
        )
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, bajo, Madrid"),
        )
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, 2ª planta, Madrid"),
        )
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, esc. A, Madrid"),
        )
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, B, Madrid"),
        )
    }

    @Test
    fun quitaPisoCuandoVaSinComas() {
        assertEquals(
            "Calle Mayor 5 Madrid",
            limpiarDireccion("Calle Mayor 5 3ºB Madrid"),
        )
        assertEquals(
            "Calle Mayor 5 Madrid",
            limpiarDireccion("Calle Mayor 5 bajo Madrid"),
        )
    }

    @Test
    fun ampliaAbreviaturas() {
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("C/ Mayor 5, Madrid"),
        )
        assertEquals(
            "Avenida de la Constitución 10, Sevilla",
            limpiarDireccion("Avda. de la Constitución 10, Sevilla"),
        )
        assertEquals(
            "Plaza del Pilar 3, Zaragoza",
            limpiarDireccion("Pza. del Pilar 3, Zaragoza"),
        )
        assertEquals(
            "Carretera de Madrid 8, Getafe",
            limpiarDireccion("Ctra. de Madrid 8, Getafe"),
        )
    }

    @Test
    fun quitaElPaisFinal() {
        assertEquals(
            "Calle Mayor 5, Madrid",
            limpiarDireccion("Calle Mayor 5, Madrid, España"),
        )
    }

    @Test
    fun conservaNumerosQueFormanParteDelNombre() {
        assertEquals(
            "Calle 25 de Abril 3, Getafe",
            limpiarDireccion("Calle 25 de Abril 3, Getafe"),
        )
        assertEquals(
            "Avenida 8 de Marzo 5, Madrid",
            limpiarDireccion("Avenida 8 de Marzo 5, Madrid"),
        )
    }

    @Test
    fun quitaSinNumero() {
        assertEquals(
            "Camino de la Huerta 7, Murcia",
            limpiarDireccion("Camino de la Huerta 7, s/n, Murcia"),
        )
    }

    @Test
    fun proponeLaCalleSinPortal() {
        assertEquals("Calle Mayor, Madrid", sinNumeroDePortal("Calle Mayor 5, Madrid"))
        assertEquals(
            "Calle 25 de Abril, Getafe",
            sinNumeroDePortal("Calle 25 de Abril 3, Getafe"),
        )
        assertEquals("Calle Mayor, Madrid", sinNumeroDePortal("Calle Mayor, 5, Madrid"))
        assertNull(sinNumeroDePortal("Calle Mayor, Madrid"))
    }

    @Test
    fun normalizaParaCompararSugerencias() {
        assertEquals(
            "calle mayor 5 madrid",
            normalizarTextoDireccion("Calle Mayor, 5, Madrid"),
        )
        assertEquals(
            "calle mayor 5 madrid",
            normalizarTextoDireccion("CALLE MAYOR 5 MADRID"),
        )
    }
}
