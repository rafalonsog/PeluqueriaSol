package com.solgarcia.estilista.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DineroTest {

    @Test
    fun `acepta el formato espanol y el punto decimal`() {
        assertEquals(1250, aCentimos("12,50"))
        assertEquals(1250, aCentimos("12.50"))
        assertEquals(1250, aCentimos("12,5"))
        assertEquals(1250, aCentimos("12.5 €"))
    }

    @Test
    fun `entiende los separadores de miles`() {
        assertEquals(123456, aCentimos("1.234,56"))
        assertEquals(123456, aCentimos("1,234.56"))
        assertEquals(123400, aCentimos("1.234"))
    }

    @Test
    fun `un texto vacio o sin numero no se puede convertir`() {
        assertNull(aCentimos(""))
        assertNull(aCentimos("   "))
        assertNull(aCentimos("doce euros"))
    }
}
