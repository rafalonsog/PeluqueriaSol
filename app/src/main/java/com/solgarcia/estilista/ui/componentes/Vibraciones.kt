package com.solgarcia.estilista.ui.componentes

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

/**
 * Vibraciones de la app.
 *
 * Son dos intensidades, según lo que va a pasar:
 * - [vibracionLigera]: al elegir una opción de una lista (una sugerencia de
 *   dirección, una clienta, una cita…).
 * - [vibracionNormal]: al confirmar que se ha creado o guardado algo.
 *
 * Las dos respetan los ajustes del móvil: si tiene apagada la vibración del
 * sistema, la app no vibra.
 *
 * Cada una devuelve la acción ya preparada, para poder llamarla desde un
 * botón o desde el interior de un `clickable`.
 */

/** Vibración suave y breve, para elegir una opción. */
@Composable
fun vibracionLigera(): () -> Unit {
    val haptico = LocalHapticFeedback.current
    return remember(haptico) {
        { haptico.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
}

/** Vibración normal, para confirmar que algo se ha creado o guardado. */
@Composable
fun vibracionNormal(): () -> Unit {
    val vista = LocalView.current
    return remember(vista) {
        { vista.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    }
}
