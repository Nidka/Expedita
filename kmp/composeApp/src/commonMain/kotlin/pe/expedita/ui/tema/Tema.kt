package pe.expedita.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Sistema visual de Expedita (kmp/docs/design-system.md): «tinta y papel». Tinta #151B2E sobre Papel #F6F4EF,
 * líneas finas en vez de sombras y un solo acento (Sello, azul). Lacre = vencido/error, Ámbar = vence hoy, Musgo = cumplido.
 * Modo oscuro: Papel #0E1220 con Tinta #ECEAE4. Los colores fuera de Material 3 están en [ColoresExpedita].
 */

private fun c(hex: Long) = Color(0xFF000000 or hex)

/** Mezcla ~10 % de [color] sobre [base]: contenedores suaves sin colores chillones. */
private fun suave(color: Color, base: Color, t: Float = 0.10f) = lerp(base, color, t)

private val ClaroEsquema: ColorScheme = run {
    val tinta = c(0x151B2E); val papel = c(0xF6F4EF); val hoja = c(0xFFFFFF); val hundida = c(0xEFECE5)
    val sello = c(0x2F4A7A); val lacre = c(0xA8321F)
    lightColorScheme(
        primary = tinta, onPrimary = papel,
        primaryContainer = hundida, onPrimaryContainer = tinta,
        secondary = sello, onSecondary = hoja,
        secondaryContainer = suave(sello, hoja), onSecondaryContainer = sello,
        tertiary = sello, onTertiary = hoja,
        tertiaryContainer = suave(sello, hoja), onTertiaryContainer = sello,
        background = papel, onBackground = tinta,
        surface = hoja, onSurface = tinta,
        surfaceVariant = hundida, onSurfaceVariant = c(0x6E6A62),
        surfaceTint = tinta,
        outline = c(0xD6D1C5), outlineVariant = c(0xE4E0D6),
        error = lacre, onError = hoja,
        errorContainer = suave(lacre, hoja), onErrorContainer = lacre,
        inverseSurface = tinta, inverseOnSurface = papel, inversePrimary = c(0x8FA8D8),
        surfaceBright = hoja, surfaceDim = hundida,
        surfaceContainerLowest = hoja, surfaceContainerLow = hoja,
        surfaceContainer = papel, surfaceContainerHigh = hundida, surfaceContainerHighest = c(0xE4E0D6),
    )
}

private val OscuroEsquema: ColorScheme = run {
    val tinta = c(0xECEAE4); val papel = c(0x0E1220); val hoja = c(0x161B2B); val hundida = c(0x1C2233)
    val sello = c(0x8FA8D8); val lacre = c(0xF08A78)
    darkColorScheme(
        primary = tinta, onPrimary = papel,
        primaryContainer = hundida, onPrimaryContainer = tinta,
        secondary = sello, onSecondary = papel,
        secondaryContainer = suave(sello, hoja), onSecondaryContainer = sello,
        tertiary = sello, onTertiary = papel,
        tertiaryContainer = suave(sello, hoja), onTertiaryContainer = sello,
        background = papel, onBackground = tinta,
        surface = hoja, onSurface = tinta,
        surfaceVariant = hundida, onSurfaceVariant = c(0x9EA3B0),
        surfaceTint = tinta,
        outline = c(0x3A4259), outlineVariant = c(0x2A3145),
        error = lacre, onError = papel,
        errorContainer = suave(lacre, hoja), onErrorContainer = lacre,
        inverseSurface = tinta, inverseOnSurface = papel, inversePrimary = c(0x2F4A7A),
        surfaceBright = hundida, surfaceDim = papel,
        surfaceContainerLowest = papel, surfaceContainerLow = hoja,
        surfaceContainer = hoja, surfaceContainerHigh = hundida, surfaceContainerHighest = c(0x2A3145),
    )
}

/**
 * Colores propios de Expedita que Material 3 no tiene. Los campos antiguos (advertencia, exito, info, azulPj,
 * destructivoSuave, ocre, separador…) se conservan y apuntan a la paleta nueva; los nuevos siguen los nombres del design system.
 */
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
    // Paleta del design system
    val tinta: Color,
    val papel: Color,
    val hoja: Color,
    val linea: Color,
    val bordeControl: Color,
    val grafito: Color,
    val textoCuerpo: Color,
    val sello: Color,
    val lacre: Color,
    val ambarPunto: Color,
    val ambarTexto: Color,
    val musgo: Color,
    // Barra lateral (escritorio)
    val lateralFondo: Color,
    val lateralTexto: Color,
    val lateralActivoFondo: Color,
    val lateralActivoTexto: Color,
    val lateralGrupo: Color,
)

private fun extra(
    oscuro: Boolean, tinta: Color, papel: Color, hoja: Color, linea: Color, bordeControl: Color, grafito: Color, textoCuerpo: Color,
    sello: Color, lacre: Color, ambarPunto: Color, ambarTexto: Color, musgo: Color,
): ColoresExpedita = ColoresExpedita(
    advertencia = ambarPunto, advertenciaTexto = ambarTexto, advertenciaSuave = suave(ambarPunto, hoja),
    exito = musgo, exitoSuave = suave(musgo, hoja),
    info = sello, infoTexto = sello, infoSuave = suave(sello, hoja),
    destructivoSuave = suave(lacre, hoja), ocre = ambarPunto, azulPj = sello, separador = linea,
    oscuro = oscuro,
    tinta = tinta, papel = papel, hoja = hoja, linea = linea, bordeControl = bordeControl, grafito = grafito, textoCuerpo = textoCuerpo,
    sello = sello, lacre = lacre, ambarPunto = ambarPunto, ambarTexto = ambarTexto, musgo = musgo,
    lateralFondo = c(0x151B2E), lateralTexto = c(0xB9BDC9), lateralActivoFondo = c(0x252C42),
    lateralActivoTexto = c(0xF6F4EF), lateralGrupo = c(0x7F8598),
)

private val ClaroExtra = extra(
    false, c(0x151B2E), c(0xF6F4EF), c(0xFFFFFF), c(0xE4E0D6), c(0xD6D1C5), c(0x6E6A62), c(0x45423C),
    c(0x2F4A7A), c(0xA8321F), c(0xD27A1C), c(0x94520A), c(0x3D6B4F),
)

private val OscuroExtra = extra(
    true, c(0xECEAE4), c(0x0E1220), c(0x161B2B), c(0x2A3145), c(0x3A4259), c(0x9EA3B0), c(0xC9CBD2),
    c(0x8FA8D8), c(0xF08A78), c(0xE9A050), c(0xE9A050), c(0x7FB894),
)

val LocalColoresExpedita = staticCompositionLocalOf { ClaroExtra }

object ExpeditaTema {
    val colores: ColoresExpedita
        @Composable @ReadOnlyComposable get() = LocalColoresExpedita.current

    /** Geist Mono 14 sp para números de expediente, horas y atajos: `Text(x, style = ExpeditaTema.mono)`. */
    val mono: TextStyle
        @Composable @ReadOnlyComposable get() = LocalMono.current

    /** Familia Newsreader (serif) para estilos propios; los títulos de Material (display/headline/titleLarge) ya la usan. */
    val serif: FontFamily
        @Composable @ReadOnlyComposable get() = LocalSerif.current
}

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TemaExpedita(oscuro: Boolean = isSystemInDarkTheme(), contenido: @Composable () -> Unit) {
    val fuentes = fuentesExpedita()
    CompositionLocalProvider(
        LocalColoresExpedita provides if (oscuro) OscuroExtra else ClaroExtra,
        LocalMono provides estiloMono(fuentes.mono),
        LocalSerif provides fuentes.serif,
    ) {
        MaterialTheme(
            colorScheme = if (oscuro) OscuroEsquema else ClaroEsquema,
            shapes = Formas,
            typography = tipografiaExpedita(fuentes),
            content = contenido,
        )
    }
}
