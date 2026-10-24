package com.solgarcia.estilista.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TelefonosTest {

    @Test
    fun `un telefono vacio no se puede usar`() {
        assertEquals(EstadoTelefono.SinTelefono, estadoTelefono(null))
        assertEquals(EstadoTelefono.SinTelefono, estadoTelefono("   "))
    }

    @Test
    fun `un numero espanol de nueve cifras pide el prefijo`() {
        assertEquals(
            EstadoTelefono.FaltaPrefijo("612345678"),
            estadoTelefono("612 34 56 78"),
        )
        assertEquals(
            EstadoTelefono.FaltaPrefijo("612345678"),
            estadoTelefono("612-345-678"),
        )
    }

    @Test
    fun `los numeros con prefijo internacional son validos`() {
        assertEquals(
            EstadoTelefono.Valido("34612345678"),
            estadoTelefono("+34 612 345 678"),
        )
        assertEquals(
            EstadoTelefono.Valido("34612345678"),
            estadoTelefono("0034 612 345 678"),
        )
        assertEquals(
            EstadoTelefono.Valido("12025550123"),
            estadoTelefono("+1 (202) 555-0123"),
        )
    }

    @Test
    fun `sin mas prefijo no se acepta un numero largo`() {
        assertEquals(
            EstadoTelefono.Invalido("34612345678"),
            estadoTelefono("34612345678"),
        )
        assertEquals(
            EstadoTelefono.Invalido("12345"),
            estadoTelefono("12345"),
        )
        assertEquals(
            EstadoTelefono.Invalido("llamar a Ana"),
            estadoTelefono("llamar a Ana"),
        )
    }

    @Test
    fun `el prefijo espanol se anade sin tocar el resto`() {
        assertEquals("+34612345678", conPrefijoEspana("612345678"))
    }

    @Test
    fun `el mensaje del recordatorio es el acordado`() {
        assertEquals(
            "Hola Ana, te recuerdo la cita de peluquería para mañana a las 10:30. " +
                "Avísame si hace falta cancelarla o moverla",
            mensajeRecordatorio("Ana", "10:30"),
        )
    }
}
