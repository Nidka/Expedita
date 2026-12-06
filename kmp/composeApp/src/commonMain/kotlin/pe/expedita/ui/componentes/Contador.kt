package pe.expedita.ui.componentes

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.NumeroAnimado

/** Número que cambia con un desplazamiento vertical de 200 ms (solo fundido si se reduce el movimiento). */
@Composable
fun Contador(
    valor: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    estilo: TextStyle = ExpeditaTema.mono.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
) {
    NumeroAnimado(valor, modifier) { v -> Text(v.toString(), color = color, style = estilo) }
}
