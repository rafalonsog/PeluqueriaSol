package com.solgarcia.estilista.ui.componentes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/**
 * Medidas comunes de todas las pantallas.
 *
 * Sirve para que todas las secciones (Agenda, Clientes, Ingresos, Gastos,
 * Informes…) tengan exactamente el mismo margen. Si algún día hay que
 * separar un poco más el contenido de la cabecera, se cambia aquí y se
 * aplica en todas a la vez.
 */
object Medidas {

    /** Margen a los lados del contenido. */
    val lateral = 16.dp

    /** Hueco entre la cabecera y el primer elemento. Es el de la Agenda. */
    val superior = 8.dp

    /** Hueco de la derecha, para que el botón flotante no tape el final. */
    val inferiorConBoton = 96.dp

    /** Hueco de abajo cuando la pantalla no tiene botón flotante. */
    val inferiorSinBoton = 32.dp

    /** Separación entre un elemento y el siguiente. */
    val entreElementos = 8.dp

    /**
     * Alto de la franja que ocupa la acción de «Volver a hoy» o «Ir al mes
     * actual» en la tarjeta del navegador de fechas.
     */
    val huecoNavegador = 16.dp

    /**
     * Margen que queda por encima y por debajo del bloque formado por la
     * fecha y su acción. Al ser iguales, el bloque va centrado en la tarjeta
     * y esta conserva el mismo alto de siempre.
     */
    val margenNavegador = 8.dp

    /** Lista de una pantalla con botón flotante. */
    val listaConBoton: PaddingValues
        get() = PaddingValues(
            start = lateral,
            end = lateral,
            top = superior,
            bottom = inferiorConBoton,
        )

    /** Lista de una pantalla sin botón flotante. */
    val listaSinBoton: PaddingValues
        get() = PaddingValues(
            start = lateral,
            end = lateral,
            top = superior,
            bottom = inferiorSinBoton,
        )
}
