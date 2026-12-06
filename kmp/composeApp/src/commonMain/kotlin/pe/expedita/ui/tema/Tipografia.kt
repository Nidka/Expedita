package pe.expedita.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font
import pe.expedita.recursos.Res
import pe.expedita.recursos.plus_jakarta_sans

/**
 * Plus Jakarta Sans (SIL OFL 1.1, ver `files/OFL-PlusJakartaSans.txt`), la misma tipografía de la web.
 * Es una fuente variable: se cargan los pesos 400 a 700 con su eje `wght`.
 */
@Composable
fun familiaExpedita(): FontFamily {
    val pesos = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
    val fuentes = pesos.map { p -> Font(Res.font.plus_jakarta_sans, p, variationSettings = FontVariation.Settings(FontVariation.weight(p.weight))) }
    return remember(fuentes) { FontFamily(fuentes) }
}

/** Typography de Material 3 con [familia] en todos los estilos. */
fun tipografiaExpedita(familia: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.f() = copy(fontFamily = familia)
    return Typography(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f(), titleMedium = base.titleMedium.f(), titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(), labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
}
