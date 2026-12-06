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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sistema visual de Expedita (kmp/docs/design-system.md): «tinta y papel». Tinta #151B2E sobre Papel #F6F4EF,
 * líneas finas en vez de sombras y un solo acento (Sello, azul). Lacre = vencido/error, Ámbar = vence hoy, Musgo = cumplido.
 * Modo oscuro: Papel #0E1220 con Tinta #ECEAE4. Cada tema tiene una variante de contraste alto. Los colores fuera de
 * Material 3 están en [ColoresExpedita].
 */

private fun c(hex: Long) = Color(0xFF000000 or hex)

/** Mezcla ~10 % de [color] sobre [base]: contenedores suaves sin colores chillones. */
private fun suave(color: Color, base: Color, t: Float = 0.10f) = lerp(base, color, t)

/** Colores base de una variante (claro/oscuro, normal/contraste alto). */
private class Paleta(
    val oscuro: Boolean, val alto: Boolean,
    val tinta: Color, val papel: Color, val hoja: Color, val hundida: Color, val linea: Color, val bordeControl: Color,
    val grafito: Color, val textoCuerpo: Color, val sello: Color, val lacre: Color, val ambarPunto: Color, val ambarTexto: Color, val musgo: Color,
)

private val PaletaClara = Paleta(
    false, false, c(0x151B2E), c(0xF6F4EF), c(0xFFFFFF), c(0xEFECE5), c(0xE4E0D6), c(0xD6D1C5),
    c(0x6E6A62), c(0x45423C), c(0x2F4A7A), c(0xA8321F), c(0xD27A1C), c(0x94520A), c(0x3D6B4F),
)

private val PaletaOscura = Paleta(
    true, false, c(0xECEAE4), c(0x0E1220), c(0x161B2B), c(0x1C2233), c(0x2A3145), c(0x3A4259),
    c(0x9EA3B0), c(0xC9CBD2), c(0x8FA8D8), c(0xF08A78), c(0xE9A050), c(0xE9A050), c(0x7FB894),
)

/** Contraste alto (claro): Grafito #3F3B35, Línea #B8B2A5, texto secundario por encima de 7:1, bordes de control más marcados. */
private val PaletaClaraAlta = Paleta(
    false, true, c(0x0B0F1C), c(0xF6F4EF), c(0xFFFFFF), c(0xE9E5DC), c(0xB8B2A5), c(0x6E6A62),
    c(0x3F3B35), c(0x26231F), c(0x1F3866), c(0x8A2312), c(0xB45F0C), c(0x6B3A05), c(0x2B5239),
)

/** Contraste alto (oscuro): equivalentes más luminosos sobre Papel oscuro. */
private val PaletaOscuraAlta = Paleta(
    true, true, c(0xFFFFFF), c(0x0A0D18), c(0x131827), c(0x1C2233), c(0x5A6482), c(0x9AA3BF),
    c(0xC9CDD8), c(0xE6E8ED), c(0xB5C7EC), c(0xFFA899), c(0xF2B060), c(0xF2B060), c(0x97D2AC),
)

private fun esquema(p: Paleta): ColorScheme {
    val tinta = p.tinta; val papel = p.papel; val hoja = p.hoja; val hundida = p.hundida; val sello = p.sello; val lacre = p.lacre
    return if (!p.oscuro) {
        lightColorScheme(
            primary = tinta, onPrimary = papel,
            primaryContainer = hundida, onPrimaryContainer = tinta,
            secondary = sello, onSecondary = hoja,
            secondaryContainer = suave(sello, hoja), onSecondaryContainer = sello,
            tertiary = sello, onTertiary = hoja,
            tertiaryContainer = suave(sello, hoja), onTertiaryContainer = sello,
            background = papel, onBackground = tinta,
            surface = hoja, onSurface = tinta,
            surfaceVariant = hundida, onSurfaceVariant = p.grafito,
            surfaceTint = tinta,
            outline = p.bordeControl, outlineVariant = p.linea,
            error = lacre, onError = hoja,
            errorContainer = suave(lacre, hoja), onErrorContainer = lacre,
            inverseSurface = tinta, inverseOnSurface = papel, inversePrimary = c(0x8FA8D8),
            surfaceBright = hoja, surfaceDim = hundida,
            surfaceContainerLowest = hoja, surfaceContainerLow = hoja,
            surfaceContainer = papel, surfaceContainerHigh = hundida, surfaceContainerHighest = p.linea,
        )
    } else {
        darkColorScheme(
            primary = tinta, onPrimary = papel,
            primaryContainer = hundida, onPrimaryContainer = tinta,
            secondary = sello, onSecondary = papel,
            secondaryContainer = suave(sello, hoja), onSecondaryContainer = sello,
            tertiary = sello, onTertiary = papel,
            tertiaryContainer = suave(sello, hoja), onTertiaryContainer = sello,
            background = papel, onBackground = tinta,
            surface = hoja, onSurface = tinta,
            surfaceVariant = hundida, onSurfaceVariant = p.grafito,
            surfaceTint = tinta,
            outline = p.bordeControl, outlineVariant = p.linea,
            error = lacre, onError = papel,
            errorContainer = suave(lacre, hoja), onErrorContainer = lacre,
            inverseSurface = tinta, inverseOnSurface = papel, inversePrimary = c(0x2F4A7A),
            surfaceBright = hundida, surfaceDim = papel,
            surfaceContainerLowest = papel, surfaceContainerLow = hoja,
            surfaceContainer = hoja, surfaceContainerHigh = hundida, surfaceContainerHighest = p.linea,
        )
    }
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
    /** Grosor del borde de los controles: 1 dp, o 1.5 dp con contraste alto. */
    val anchoBordeControl: Dp = 1.dp,
)

private fun extra(p: Paleta): ColoresExpedita {
    val hoja = p.hoja
    return ColoresExpedita(
        advertencia = p.ambarPunto, advertenciaTexto = p.ambarTexto, advertenciaSuave = suave(p.ambarPunto, hoja),
        exito = p.musgo, exitoSuave = suave(p.musgo, hoja),
        info = p.sello, infoTexto = p.sello, infoSuave = suave(p.sello, hoja),
        destructivoSuave = suave(p.lacre, hoja), ocre = p.ambarPunto, azulPj = p.sello, separador = p.linea,
        oscuro = p.oscuro,
        tinta = p.tinta, papel = p.papel, hoja = hoja, linea = p.linea, bordeControl = p.bordeControl, grafito = p.grafito, textoCuerpo = p.textoCuerpo,
        sello = p.sello, lacre = p.lacre, ambarPunto = p.ambarPunto, ambarTexto = p.ambarTexto, musgo = p.musgo,
        lateralFondo = c(0x151B2E),
        lateralTexto = if (p.alto) c(0xE4E6EC) else c(0xB9BDC9),
        lateralActivoFondo = c(0x252C42),
        lateralActivoTexto = c(0xF6F4EF),
        lateralGrupo = if (p.alto) c(0xB4BACB) else c(0x7F8598),
        anchoBordeControl = if (p.alto) 1.5.dp else 1.dp,
    )
}

private val ClaroEsquema = esquema(PaletaClara)
private val OscuroEsquema = esquema(PaletaOscura)
private val ClaroAltoEsquema = esquema(PaletaClaraAlta)
private val OscuroAltoEsquema = esquema(PaletaOscuraAlta)
private val ClaroExtra = extra(PaletaClara)
private val OscuroExtra = extra(PaletaOscura)
private val ClaroAltoExtra = extra(PaletaClaraAlta)
private val OscuroAltoExtra = extra(PaletaOscuraAlta)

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

/**
 * Tema de la app. [oscuro] decide claro/oscuro; el contraste alto y la escala de texto salen de
 * [LocalPreferenciasAccesibilidad] (la escala se multiplica por la de fuente del sistema y no toca los dp).
 */
@Composable
fun TemaExpedita(oscuro: Boolean = isSystemInDarkTheme(), contenido: @Composable () -> Unit) {
    val fuentes = fuentesExpedita()
    val prefs = LocalPreferenciasAccesibilidad.current
    val alto = prefs.contrasteAlto
    val d = LocalDensity.current
    val densidad = remember(d.density, d.fontScale, prefs.textoEscala) { Density(d.density, d.fontScale * prefs.textoEscala) }
    CompositionLocalProvider(
        LocalColoresExpedita provides when {
            oscuro && alto -> OscuroAltoExtra
            oscuro -> OscuroExtra
            alto -> ClaroAltoExtra
            else -> ClaroExtra
        },
        LocalMono provides estiloMono(fuentes.mono),
        LocalSerif provides fuentes.serif,
        LocalDensity provides densidad,
    ) {
        MaterialTheme(
            colorScheme = when {
                oscuro && alto -> OscuroAltoEsquema
                oscuro -> OscuroEsquema
                alto -> ClaroAltoEsquema
                else -> ClaroEsquema
            },
            shapes = Formas,
            typography = tipografiaExpedita(fuentes),
            content = contenido,
        )
    }
}

/**
 * Superficie de tinta: lo que va dentro usa la paleta oscura (texto claro, botones invertidos) aunque la app esté en claro.
 * Para bandas de tinta como el saludo de Hoy o la entrada. Respeta el contraste alto.
 */
@Composable
fun SuperficieTinta(contenido: @Composable () -> Unit) {
    val alto = LocalPreferenciasAccesibilidad.current.contrasteAlto
    CompositionLocalProvider(LocalColoresExpedita provides if (alto) OscuroAltoExtra else OscuroExtra) {
        MaterialTheme(
            colorScheme = if (alto) OscuroAltoEsquema else OscuroEsquema,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography,
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                content = contenido,
            )
        }
    }
}

/** Fondo de las bandas de tinta: Tinta en claro; en oscuro, un tono apenas más alto que la hoja para que se distinga. */
val ColoresExpedita.fondoBandaTinta: Color get() = if (oscuro) Color(0xFF1C2233) else tinta
