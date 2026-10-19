package com.solgarcia.estilista.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Tipografía base. Se parte de la de Material 3 subiendo un poco los pesos
 * para que los títulos se vean con más carácter.
 */
val Tipografia = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
        bodyLarge = base.bodyLarge.copy(lineHeight = 22.sp),
        bodyMedium = base.bodyMedium.copy(lineHeight = 20.sp),
    )
}

/**
 * Tamaño de letra **fijo**, que no cambia cuando el móvil tiene la letra
 * grande.
 *
 * El usuario puede poner la letra del móvil al 150% o más. El contenido (las
 * listas, los formularios, los mensajes) sí debe crecer con ella, que para eso
 * la ha puesto. Pero las partes con el espacio contado —las barras, las
 * cabeceras, las cifras de los resúmenes y las etiquetas— se miden en dp para
 * que no se partan en dos líneas ni se corten.
 */
@Composable
fun tamFijo(valor: Dp): TextUnit = with(LocalDensity.current) { valor.toSp() }

/** Cifras grandes de los resúmenes. */
val EstiloCifraGrande = TextStyle(
    fontSize = 24.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.sp,
)

/** Título que se pone encima de las cifras, en las tarjetas de resumen. */
val EstiloEtiquetaCifra = TextStyle(
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.8.sp,
)
