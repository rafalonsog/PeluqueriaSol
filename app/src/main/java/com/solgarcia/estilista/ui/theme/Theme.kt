package com.solgarcia.estilista.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Colores propios de la marca que no encajan en el esquema estándar de Material.
 * Se reparten por toda la app a través de [ColoresMarca].
 */
data class ColoresMarca(
    /** Color de fondo de las cabeceras. */
    val barra: Color,
    /** Color del texto de las cabeceras. */
    val textoBarra: Color,
    /** Acento claro (platino): el que mejor se lee sobre el fondo actual. */
    val platino: Color,
    /** Relleno del acento muy suave. */
    val platinoSuave: Color,
    /** Azul vivo liso, sin degradado: cabeceras de fecha y elementos activos. */
    val acento: Color,
    /** Inicio y fin del degradado que llevan las tarjetas destacadas. */
    val degradadoInicio: Color,
    val degradadoFin: Color,
    /** Color de las tarjetas normales. */
    val tarjeta: Color,
    /** Línea suave para separar. */
    val linea: Color,
    /** Relleno translúcido del botón con aspecto de cristal. */
    val cristal: Color,
    /** Borde brillante del botón de cristal. */
    val cristalBorde: Color,
    /** Canto de arriba del botón de cristal: donde entra la luz. */
    val cristalBordeArriba: Color,
    /** Canto de abajo del botón de cristal: donde se queda la sombra. */
    val cristalBordeAbajo: Color,
    /** Luz que entra por arriba dentro del cristal. */
    val cristalBrillo: Color,
    /** Sombra que se queda dentro abajo del cristal. */
    val cristalSombra: Color,
    /** Letra del botón de cristal. */
    val cristalLetra: Color,
    val esOscuro: Boolean,
)

val ColoresMarcaClaro = ColoresMarca(
    barra = AzulMarino,
    textoBarra = Blanco,
    platino = PlatinoOscuro,
    platinoSuave = Perla,
    acento = AzulVivo,
    degradadoInicio = AzulMarino,
    degradadoFin = AzulVivo,
    tarjeta = Blanco,
    linea = Arena,
    cristal = CristalClaro,
    cristalBorde = CristalBorde,
    cristalBordeArriba = CristalBordeArriba,
    cristalBordeAbajo = CristalBordeAbajo,
    cristalBrillo = CristalBrillo,
    cristalSombra = CristalSombra,
    cristalLetra = CristalLetraClara,
    esOscuro = false,
)

val ColoresMarcaOscuro = ColoresMarca(
    barra = AzulBarraOscura,
    textoBarra = PlatinoClaro,
    platino = PlatinoClaro,
    platinoSuave = PerlaOscura,
    acento = AzulVivo,
    degradadoInicio = AzulMarino,
    degradadoFin = AzulVivo,
    tarjeta = AzulSuperficieOscura,
    linea = AzulVarianteOscura,
    cristal = CristalOscuro,
    cristalBorde = CristalBordeOscuro,
    cristalBordeArriba = CristalBordeArribaOscuro,
    cristalBordeAbajo = CristalBordeAbajoOscuro,
    cristalBrillo = CristalBrillo,
    cristalSombra = CristalSombra,
    cristalLetra = CristalLetraOscura,
    esOscuro = true,
)

val ColoresDeLaMarca = staticCompositionLocalOf { ColoresMarcaClaro }

/** Atajo para leer los colores de marca desde cualquier pantalla. */
val marca: ColoresMarca
    @Composable
    @ReadOnlyComposable
    get() = ColoresDeLaMarca.current

// Los dos esquemas de Material se montan también con los nombres de Color.kt,
// así que no hay ni un color escrito a mano fuera de ese fichero.
private val EsquemaClaro = lightColorScheme(
    primary = AzulMarino,
    onPrimary = Blanco,
    primaryContainer = AzulHielo,
    onPrimaryContainer = SobreAzulHielo,
    secondary = PlatinoOscuro,
    onSecondary = Blanco,
    secondaryContainer = Perla,
    onSecondaryContainer = SobrePerla,
    tertiary = Teal,
    onTertiary = Blanco,
    tertiaryContainer = TealSuave,
    onTertiaryContainer = TealTextoOscuro,
    background = Crema,
    onBackground = TextoOscuro,
    surface = Blanco,
    onSurface = TextoOscuro,
    surfaceVariant = Arena,
    onSurfaceVariant = TextoTenueOscuro,
    surfaceContainerLowest = BlancoPuro,
    surfaceContainerLow = ArenaMuyClara,
    surfaceContainer = ArenaMenu,
    surfaceContainerHigh = ArenaDialogo,
    surfaceContainerHighest = ArenaClara,
    surfaceTint = AzulMarino,
    inverseSurface = TextoOscuro,
    inverseOnSurface = Crema,
    inversePrimary = AzulCielo,
    scrim = AzulMarino,
    outline = ContornoClaro,
    outlineVariant = ContornoSuaveClaro,
    error = RojoAviso,
    onError = Blanco,
    errorContainer = AvisoSuave,
    onErrorContainer = AvisoTextoOscuro,
)

private val EsquemaOscuro = darkColorScheme(
    primary = PlatinoClaro,
    onPrimary = SobrePlatino,
    primaryContainer = AzulContenedorOscuro,
    onPrimaryContainer = SobreAzulCampo,
    secondary = AzulCielo,
    onSecondary = SobreAzulCielo,
    secondaryContainer = AzulSecundarioOscuro,
    onSecondaryContainer = SobreAzulSecundario,
    tertiary = TealClaro,
    onTertiary = TealTextoOscuro,
    tertiaryContainer = TealOscuro,
    onTertiaryContainer = TealSuave,
    background = AzulProfundo,
    onBackground = TextoClaro,
    surface = AzulSuperficieOscura,
    onSurface = TextoClaro,
    surfaceVariant = AzulVarianteOscura,
    onSurfaceVariant = TextoTenueClaro,
    surfaceContainerLowest = AzulHundidoOscuro,
    surfaceContainerLow = AzulSuperficieBaja,
    surfaceContainer = AzulSuperficieMedia,
    surfaceContainerHigh = AzulSuperficieAlta,
    surfaceContainerHighest = AzulCampoOscuro,
    surfaceTint = AzulVivo,
    inverseSurface = TextoClaro,
    inverseOnSurface = TextoOscuro,
    inversePrimary = AzulMarino,
    scrim = AzulAtenuadoOscuro,
    outline = ContornoOscuro,
    outlineVariant = AzulLineaOscura,
    error = RojoAvisoOscuro,
    onError = AvisoTextoClaro,
    errorContainer = AvisoContenedorOscuro,
    onErrorContainer = AvisoSuave,
)

/** Esquinas redondeadas, algo más generosas que las de serie. */
private val Formas = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EstilistaTheme(
    modoOscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        ColoresDeLaMarca provides if (modoOscuro) ColoresMarcaOscuro else ColoresMarcaClaro
    ) {
        MaterialTheme(
            colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
            typography = Tipografia,
            shapes = Formas,
            content = content,
        )
    }
}
