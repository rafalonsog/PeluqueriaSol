package com.solgarcia.estilista.util

/**
 * Resumen corto de los servicios de una cita para la agenda.
 *
 * Con uno se enseña su nombre; con dos, «Corte + Tinte»; con más, el primero y
 * cuántos más hay, para que la tarjeta no se llene de texto. El desglose
 * completo se ve al abrir la cita.
 */
fun resumenDeServicios(nombres: List<String>): String {
    val limpios = nombres.map { it.trim() }.filter { it.isNotEmpty() }
    return when (limpios.size) {
        0 -> ""
        1 -> limpios[0]
        2 -> "${limpios[0]} + ${limpios[1]}"
        else -> "${limpios[0]} + ${limpios.size - 1} servicios"
    }
}
