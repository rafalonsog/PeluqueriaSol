package com.solgarcia.estilista.ui.componentes

import android.view.MotionEvent
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalView
import kotlin.math.abs

/**
 * Añade el «clic» del sistema a cada interacción de la pantalla.
 *
 * Se coloca en la raíz de la app y en las ventanas que van aparte (los
 * diálogos y la hoja de detalle de una cita), para que suene en todas.
 *
 * El sonido es el mismo que hacen los botones del propio móvil, así que
 * respeta los ajustes del usuario: si tiene apagados los sonidos de toque,
 * no suena. Los arrastres (deslizar una lista) no suenan, solo los toques.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Modifier.sonidoAlTocar(): Modifier {
    val vista = LocalView.current
    val seguimiento = remember { SeguimientoToque() }
    return this.pointerInteropFilter { evento ->
        when (evento.actionMasked) {
            MotionEvent.ACTION_DOWN -> seguimiento.reiniciar(evento.x, evento.y)
            MotionEvent.ACTION_MOVE -> seguimiento.mover(evento.x, evento.y)
            MotionEvent.ACTION_UP -> {
                if (seguimiento.esToqueSimple()) {
                    vista.playSoundEffect(SoundEffectConstants.CLICK)
                }
            }
            MotionEvent.ACTION_CANCEL -> seguimiento.cancelar()
        }
        false
    }
}

/** Distancia en píxeles a partir de la cual un toque se considera arrastre. */
private const val UMBRAL_MOVIMIENTO = 24f

/** Guarda lo justo para saber si un gesto ha sido un toque o un arrastre. */
private class SeguimientoToque {

    private var x = 0f
    private var y = 0f
    private var movido = false

    fun reiniciar(nuevaX: Float, nuevaY: Float) {
        x = nuevaX
        y = nuevaY
        movido = false
    }

    fun mover(nuevaX: Float, nuevaY: Float) {
        if (abs(nuevaX - x) > UMBRAL_MOVIMIENTO || abs(nuevaY - y) > UMBRAL_MOVIMIENTO) {
            movido = true
        }
    }

    fun esToqueSimple(): Boolean = !movido

    fun cancelar() {
        movido = true
    }
}
