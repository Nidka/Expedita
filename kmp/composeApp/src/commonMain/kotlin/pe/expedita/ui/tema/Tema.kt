package pe.expedita.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * Sistema visual de Expedita (src/index.css): guinda institucional, azul PJ, ocre y neutros cálidos tipo papel.
 * Modo oscuro: carbón azulado con acento rosado/ocre.
 */

private fun c(hex: Long) = Color(0xFF000000 or hex)

private val ClaroEsquema: ColorScheme = lightColorScheme(
    primary = c(0x8C1D2B),
    onPrimary = c(0xFFFFFF),
    primaryContainer = c(0xF3DDE0),
    onPrimaryContainer = c(0x5C1019),
    secondary = c(0x1F3B57),
    onSecondary = c(0xFFFFFF),
    secondaryContainer = c(0xE7ECF2),
    onSecondaryContainer = c(0x1F3B57),
    tertiary = c(0x8A5F17),
    onTertiary = c(0xFFFFFF),
    tertiaryContainer = c(0xF5ECDA),
    onTertiaryContainer = c(0x8A5F17),
    background = c(0xF4F2EE),
    onBackground = c(0x1C1B19),
    surface = c(0xFFFFFF),
    onSurface = c(0x1C1B19),
    surfaceVariant = c(0xEEEBE5),
    onSurfaceVariant = c(0x6B6660),
    surfaceTint = c(0x8C1D2B),
    outline = c(0xD3CEC5),
    outlineVariant = c(0xE2DED6),
    error = c(0xC4291C),
    onError = c(0xFFFFFF),
    errorContainer = c(0xFCEBE9),
    onErrorContainer = c(0xC4291C),
    surfaceBright = c(0xFFFFFF),
    surfaceDim = c(0xEEEBE5),
    surfaceContainerLowest = c(0xFFFFFF),
    surfaceContainerLow = c(0xFAF9F6),
    surfaceContainer = c(0xF4F2EE),
    surfaceContainerHigh = c(0xEEEBE5),
    surfaceContainerHighest = c(0xE9E5DE),
)

private val OscuroEsquema: ColorScheme = darkColorScheme(
    primary = c(0xE98A90),
    onPrimary = c(0x2A0A0E),
    primaryContainer = c(0x4A1A20),
    onPrimaryContainer = c(0xF6C9CC),
    secondary = c(0xC7D6E6),
    onSecondary = c(0x1E2A37),
    secondaryContainer = c(0x1E2A37),
    onSecondaryContainer = c(0xC7D6E6),
    tertiary = c(0xE1B65C),
    onTertiary = c(0x1A1305),
    tertiaryContainer = c(0x2A2215),
    onTertiaryContainer = c(0xE8C77F),
    background = c(0x0F1419),
    onBackground = c(0xECEAE6),
    surface = c(0x161C23),
    onSurface = c(0xECEAE6),
    surfaceVariant = c(0x1D242C),
    onSurfaceVariant = c(0x9AA3AD),
    surfaceTint = c(0xE98A90),
    outline = c(0x36404B),
    outlineVariant = c(0x27303A),
    error = c(0xFF8A65),
    onError = c(0x2A0A0E),
    errorContainer = c(0x35191A),
    onErrorContainer = c(0xFF8A65),
    surfaceBright = c(0x1B222A),
    surfaceDim = c(0x0F1419),
    surfaceContainerLowest = c(0x0F1419),
    surfaceContainerLow = c(0x12181E),
    surfaceContainer = c(0x161C23),
    surfaceContainerHigh = c(0x1B222A),
    surfaceContainerHighest = c(0x212931),
)

/** Colores propios de Expedita que Material 3 no tiene (advertencia, éxito, info, marcas de gráficos). */
@Immutable
class ColoresExpedita(
    val advertencia: Color,
    val advertenciaTexto: Color,
    val advertenciaSuave: Color,
    val exito: Color,
    val exitoSuave: Color,
    val info: Color,
    val infoTexto: Color,
    val infoSuave: Color,
    val destructivoSuave: Color,
    val ocre: Color,
    val azulPj: Color,
    val separador: Color,
    val oscuro: Boolean,
)

private val ClaroExtra = ColoresExpedita(
    advertencia = c(0xD97A2B), advertenciaTexto = c(0xA8410A), advertenciaSuave = c(0xFDF0E7),
    exito = c(0x23704A), exitoSuave = c(0xE5F2EA),
    info = c(0x3B6E9C), infoTexto = c(0x1F4E79), infoSuave = c(0xE7EEF5),
    destructivoSuave = c(0xFCEBE9), ocre = c(0xC9963A), azulPj = c(0x264769), separador = c(0xECE8E1),
    oscuro = false,
)

private val OscuroExtra = ColoresExpedita(
    advertencia = c(0xF0A15E), advertenciaTexto = c(0xF0A15E), advertenciaSuave = c(0x33220F),
    exito = c(0x5CC28E), exitoSuave = c(0x11291C),
    info = c(0x6E95BD), infoTexto = c(0x9DBDDE), infoSuave = c(0x18283A),
    destructivoSuave = c(0x35191A), ocre = c(0xE1B65C), azulPj = c(0x6E95BD), separador = c(0x212931),
    oscuro = true,
)

val LocalColoresExpedita = staticCompositionLocalOf { ClaroExtra }

object ExpeditaTema {
    val colores: ColoresExpedita
        @Composable @ReadOnlyComposable get() = LocalColoresExpedita.current
}

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TemaExpedita(oscuro: Boolean = isSystemInDarkTheme(), contenido: @Composable () -> Unit) {
    CompositionLocalProvider(LocalColoresExpedita provides if (oscuro) OscuroExtra else ClaroExtra) {
        MaterialTheme(
            colorScheme = if (oscuro) OscuroEsquema else ClaroEsquema,
            shapes = Formas,
            typography = tipografiaExpedita(familiaExpedita()),
            content = contenido,
        )
    }
}
