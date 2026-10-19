package com.solgarcia.estilista.ui.componentes

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.ui.theme.Transparente
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.ui.theme.tamFijo

/**
 * Cristal de verdad.
 *
 * La pantalla graba lo que se ve en una capa y los botones de cristal lo
 * muestran **desenfocado** detrás, como el cristal de las ventanas de los
 * sistemas modernos. Ya no es un color translúcido: se ve de verdad lo que
 * hay detrás, difuminado.
 *
 * El desenfoque de verdad lo hace el sistema y solo funciona en Android 12 o
 * superior. En el móvil de la app (Android 16) funciona; en versiones
 * anteriores el botón se queda con el velo liso, sin romperse nada.
 */

/** ¿El sistema sabe desenfuar? (Android 12 o superior). */
private val hayDesenfoque: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Cuánto se difumina el fondo del botón. */
private val RadioDesenfoque = 24.dp

/**
 * Guarda la copia del fondo de la pantalla para poder difuminarla.
 *
 * Lo crea [rememberCristal] y lo comparten la pantalla (que graba el fondo) y
 * sus botones de cristal (que lo enseñan difuminado).
 */
class CristalController internal constructor(val capa: GraphicsLayer) {

    /** De dónde está la capa respecto a la pantalla. */
    var origen by mutableStateOf(Offset.Zero)
        internal set

    /** Si ya se ha grabado el fondo; hasta entonces no se dibuja cristal. */
    var hayFondo by mutableStateOf(false)
        internal set
}

/** Crea el contenedor del cristal de una pantalla. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun rememberCristal(): CristalController {
    val capa = rememberGraphicsLayer()
    return remember(capa) { CristalController(capa) }
}

/**
 * Envuelve el contenido de la pantalla y graba lo que se ve, para que los
 * botones de cristal puedan mostrarlo difuminado.
 *
 * Hay que ponerlo alrededor del contenido de la pantalla (la lista), nunca
 * alrededor del botón de cristal: si no, el botón se grabaría a sí mismo.
 */
@Composable
fun ContenidoCristal(
    cristal: CristalController,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit,
) {
    Box(
        modifier
            .onGloballyPositioned { coordenadas ->
                cristal.origen = coordenadas.positionInRoot()
            }
            .drawWithContent {
                // Se graba lo que se ve y se dibuja igual: la copia grabada
                // solo se usa, difuminada, debajo de los botones de cristal.
                cristal.capa.record {
                    this@drawWithContent.drawContent()
                }
                cristal.hayFondo = true
                drawContent()
            }
    ) {
        contenido()
    }
}

/**
 * Botón flotante de cristal: se ve difuminado lo que hay detrás, con un velo
 * translúcido encima, un borde fino y una sombra suave.
 *
 * El velo y la letra están calculados para que el texto siempre tenga al
 * menos 4,5:1 de contraste (WCAG AA) con cualquiera de los fondos de la app:
 * en modo claro el peor caso da 4,91:1 y en modo oscuro 4,86:1.
 */
@Composable
fun BotonFlotanteCristal(
    texto: String,
    icono: ImageVector,
    onClick: () -> Unit,
    cristal: CristalController,
    modifier: Modifier = Modifier,
) {
    val forma = RoundedCornerShape(percent = 50)
    // Dónde está el botón respecto a la pantalla, para colocar debajo el
    // fondo grabado.
    var posicion by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coordenadas -> posicion = coordenadas.positionInRoot() }
            .shadow(8.dp, forma, clip = false)
            .clip(forma),
    ) {
        // 1) El fondo de verdad, difuminado.
        if (hayDesenfoque && cristal.hayFondo) {
            Box(
                Modifier
                    .matchParentSize()
                    .blur(RadioDesenfoque, BlurredEdgeTreatment.Rectangle)
                    .drawWithContent {
                        // La capa está grabada con respecto al contenido de la
                        // pantalla; aquí se coloca justo debajo del botón.
                        val desplazamiento = cristal.origen - posicion
                        translate(desplazamiento.x, desplazamiento.y) {
                            drawLayer(cristal.capa)
                        }
                    }
            )
        }

        // 2) El velo del cristal.
        Box(Modifier.matchParentSize().background(marca.cristal))

        // 3) La luz: por arriba entra el brillo y por abajo se queda la sombra.
        //     Es lo que hace que un panel se lea como cristal y no como un
        //     botón.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to marca.cristalBrillo,
                    0.5f to Transparente,
                    0.72f to Transparente,
                    1f to marca.cristalSombra,
                )
            )
        )

        // 4) El borde con degradado (luz arriba, sombra abajo) y el contenido.
        Surface(
            onClick = onClick,
            shape = forma,
            color = Transparente,
            contentColor = marca.cristalLetra,
            modifier = Modifier.border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        0f to marca.cristalBordeArriba,
                        1f to marca.cristalBordeAbajo,
                    ),
                ),
                forma,
            ),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .padding(start = 16.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    icono,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                // Tamaño fijo: el botón flotante tiene su sitio en la pantalla y
                // con la letra grande se comía media lista.
                Text(texto, style = MaterialTheme.typography.labelLarge, fontSize = tamFijo(14.dp))
            }
        }
    }
}
