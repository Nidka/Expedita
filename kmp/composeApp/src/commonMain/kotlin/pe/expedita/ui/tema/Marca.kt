package pe.expedita.ui.tema

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Símbolo de la marca (gato asomando de una carpeta), tomado de `docs/marca/michi.svg`:
 * viewBox 112 180 238 206, por eso el grupo se traslada (-112, -180) y el viewport es 238 x 206.
 */
val SimboloMichi: ImageVector = ImageVector.Builder("Expedita", 238.dp, 206.dp, 238f, 206f).apply {
    group(translationX = -112f, translationY = -180f) {
        addPath(
            pathData = addPathNodes("M129 276Q138 235 154 197Q159 185 169 192L216 227H238L284 192Q294 185 299 197Q316 236 326 278H263Q258 278 255 275L243 263Q239 259 233 259H160Q151 259 142 263Z"),
            fill = SolidColor(Color.Black),
        )
        addPath(
            pathData = addPathNodes("M116 293Q116 285 124 282L147 273Q152 270 158 270H230Q236 270 240 274L252 287Q255 290 260 290H339Q348 290 345 299L321 375Q319 382 311 382H123Q116 382 116 375Z"),
            fill = SolidColor(Color.Black),
        )
    }
}.build()

/** Símbolo de Expedita en un solo color (por defecto, Tinta). El tamaño lo da [modifier]; conserva la proporción 238:206. */
@Composable
fun SimboloExpedita(modifier: Modifier = Modifier, color: Color = ExpeditaTema.colores.tinta) {
    Icon(SimboloMichi, contentDescription = "Expedita", modifier = modifier.aspectRatio(238f / 206f), tint = color)
}

/** Logotipo: símbolo + «expedita» en Newsreader. [tamaño] es el alto del símbolo; el texto se escala con él. */
@Composable
fun LogotipoExpedita(modifier: Modifier = Modifier, color: Color = ExpeditaTema.colores.tinta, tamaño: Dp = 28.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(tamaño * 0.3f)) {
        Icon(SimboloMichi, contentDescription = null, modifier = Modifier.height(tamaño).aspectRatio(238f / 206f), tint = color)
        Text(
            "expedita",
            color = color,
            style = TextStyle(
                fontFamily = ExpeditaTema.serif,
                fontWeight = FontWeight.Medium,
                fontSize = (tamaño.value * 0.85f).sp,
                letterSpacing = (-0.02f * tamaño.value * 0.85f).sp,
            ),
            maxLines = 1,
        )
    }
}
