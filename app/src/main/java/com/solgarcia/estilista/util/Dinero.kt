package com.solgarcia.estilista.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat

/**
 * Los importes se manejan siempre en céntimos (números enteros) para evitar
 * errores de redondeo. Aquí solo se convierten a texto y desde texto.
 */

private val FORMATO_MONEDA: NumberFormat =
    NumberFormat.getCurrencyInstance(IDIOMA_ES)

private val FORMATO_NUMERO: NumberFormat =
    NumberFormat.getNumberInstance(IDIOMA_ES).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

/** "1250" -> "12,50 €" */
fun euros(centimos: Int): String = FORMATO_MONEDA.format(centimos / 100.0)

/** "1250" -> "12,50" (sin símbolo, para campos de formulario) */
fun eurosSinSimbolo(centimos: Int): String = FORMATO_NUMERO.format(centimos / 100.0)

/**
 * Convierte lo escrito por la persona usuaria a céntimos.
 * Acepta "12", "12,5", "12.50" y "12,50 €".
 * Devuelve null si no se entiende.
 */
fun aCentimos(texto: String): Int? {
    val limpio = texto
        .replace("€", "")
        .replace(" ", "")
        .replace(".", "")
        .replace(',', '.')
        .trim()
    if (limpio.isEmpty()) return null
    val numero = limpio.toBigDecimalOrNull() ?: return null
    return numero.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toInt()
}
