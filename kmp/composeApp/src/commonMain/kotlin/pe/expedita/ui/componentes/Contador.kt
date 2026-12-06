package pe.expedita.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/** Número que sube hasta su valor (600 ms, curva de salida), como Contador.tsx. */
@Composable
fun Contador(
    valor: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    estilo: TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
) {
    // Se muestra el valor real desde el primer cuadro; solo los cambios posteriores suben animados.
    val mostrado by animateIntAsState(valor, tween(600, easing = FastOutSlowInEasing), label = "contador")
    Text(mostrado.toString(), modifier, color = color, style = estilo)
}
