package pe.expedita.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import pe.expedita.ui.tema.ExpeditaTema

/** Número que sube hasta su valor (600 ms, curva de salida), como Contador.tsx. */
@Composable
fun Contador(
    valor: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    estilo: TextStyle = ExpeditaTema.mono.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
) {
    // Se muestra el valor real desde el primer cuadro; solo los cambios posteriores suben animados.
    val mostrado by animateIntAsState(valor, tween(600, easing = FastOutSlowInEasing), label = "contador")
    Text(mostrado.toString(), modifier, color = color, style = estilo)
}
