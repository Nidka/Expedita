package pe.expedita.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import pe.expedita.recursos.Res
import pe.expedita.recursos.geist
import pe.expedita.recursos.geist_mono
import pe.expedita.recursos.newsreader

/**
 * Tipografías del design system (todas SIL OFL 1.1, licencias en `files/OFL-*.txt`), fuentes variables:
 * - Newsreader (serif, ejes wght + opsz): logotipo y títulos de página.
 * - Geist (sans, wght): toda la interfaz.
 * - Geist Mono (wght): números de expediente, horas, atajos.
 */
class FuentesExpedita(val serif: FontFamily, val sans: FontFamily, val mono: FontFamily)

@Composable
fun fuentesExpedita(): FuentesExpedita {
    val pesos = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
    val serif = pesos.map { p ->
        Font(Res.font.newsreader, p, variationSettings = FontVariation.Settings(FontVariation.weight(p.weight), FontVariation.Setting("opsz", 24f)))
    }
    val sans = pesos.map { p -> Font(Res.font.geist, p, variationSettings = FontVariation.Settings(FontVariation.weight(p.weight))) }
    val mono = pesos.map { p -> Font(Res.font.geist_mono, p, variationSettings = FontVariation.Settings(FontVariation.weight(p.weight))) }
    return remember(serif, sans, mono) { FuentesExpedita(FontFamily(serif), FontFamily(sans), FontFamily(mono)) }
}

/** Estilo para números de expediente, horas y atajos (Geist Mono 14 sp). */
fun estiloMono(familia: FontFamily) = TextStyle(fontFamily = familia, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)

internal val LocalMono = compositionLocalOf { TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp) }
internal val LocalSerif = compositionLocalOf<FontFamily> { FontFamily.Serif }

/** Typography de Material 3 según el design system: serif en display/headline/titleLarge, Geist en el resto. */
fun tipografiaExpedita(f: FuentesExpedita): Typography {
    fun estilo(familia: FontFamily, tam: Int, linea: Int, peso: FontWeight = FontWeight.Normal, espacio: Double = 0.0) =
        TextStyle(fontFamily = familia, fontSize = tam.sp, lineHeight = linea.sp, fontWeight = peso, letterSpacing = espacio.sp)
    return Typography(
        displayLarge = estilo(f.serif, 48, 54, espacio = -0.5),
        displayMedium = estilo(f.serif, 40, 46, espacio = -0.4),
        displaySmall = estilo(f.serif, 36, 42, espacio = -0.3),
        headlineLarge = estilo(f.serif, 28, 34, espacio = -0.2),
        headlineMedium = estilo(f.serif, 26, 32, espacio = -0.2),
        headlineSmall = estilo(f.serif, 23, 30, espacio = -0.1),
        titleLarge = estilo(f.serif, 21, 28, FontWeight.Medium),
        titleMedium = estilo(f.sans, 17, 24, FontWeight.Medium),
        titleSmall = estilo(f.sans, 15, 22, FontWeight.Medium),
        bodyLarge = estilo(f.sans, 16, 24),
        bodyMedium = estilo(f.sans, 15, 22),
        bodySmall = estilo(f.sans, 13, 18),
        labelLarge = estilo(f.sans, 14, 20, FontWeight.Medium),
        labelMedium = estilo(f.sans, 13, 18, FontWeight.Medium),
        labelSmall = estilo(f.sans, 12, 16, FontWeight.Medium),
    )
}
