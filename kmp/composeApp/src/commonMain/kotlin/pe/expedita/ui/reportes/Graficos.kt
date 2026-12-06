package pe.expedita.ui.reportes

import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import pe.expedita.domain.FilaConteo
import pe.expedita.domain.SemanaConteo
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fase2b.colorGrafico
import pe.expedita.ui.fecha

/** «5/11» */
fun fechaDiaMes(f: LocalDate): String = "${f.day}/${f.month.ordinal + 1}"

/**
 * Gráficos de una sola serie dibujados con Canvas (Graficos.tsx): un color, barras con extremo redondeado de 4 px
 * anclado a la base, 2 px de separación, valores como texto y siempre una vista en tabla.
 */
@Composable
fun Grafico(titulo: String, descripcion: String? = null, tabla: @Composable () -> Unit, contenido: @Composable () -> Unit) {
    var verTabla by remember { mutableStateOf(false) }
    Tarjeta {
        Column {
            Text(titulo, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            if (descripcion != null) Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        contenido()
        BotonTexto(if (verTabla) "Ocultar la tabla" else "Ver como tabla", { verTabla = !verTabla })
        if (verTabla) tabla()
    }
}

@Composable
fun TablaSimple(columnas: List<String>, filas: List<List<String>>) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            columnas.forEachIndexed { i, c ->
                Text(
                    c,
                    Modifier.weight(if (i == 0) 3f else 1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
                )
            }
        }
        Separador()
        for (f in filas) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                f.forEachIndexed { j, v ->
                    Text(v, Modifier.weight(if (j == 0) 3f else 1f), style = MaterialTheme.typography.bodyMedium, textAlign = if (j == 0) TextAlign.Start else TextAlign.End)
                }
            }
            Separador()
        }
    }
}

/** Barras horizontales ordenadas: etiqueta a la izquierda y valor al final de la barra. */
@Composable
fun BarrasHorizontales(filas: List<FilaConteo>, unidad: Pair<String, String>, max: Int = 8) {
    val visibles = filas.take(max)
    val resto = filas.drop(max).sumOf { it.n }
    val datos = if (resto > 0) visibles + FilaConteo("Otros (${filas.size - max})", resto) else visibles
    val mayor = maxOf(1, datos.maxOfOrNull { it.n } ?: 1)
    if (datos.isEmpty()) {
        Text("Sin datos en este periodo.", Modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val color = colorGrafico()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (f in datos) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(f.clave, Modifier.width(120.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Canvas(Modifier.weight(1f).height(14.dp)) {
                    val ancho = size.width * maxOf(0.02f, f.n.toFloat() / mayor)
                    drawRoundRect(color, Offset.Zero, Size(ancho, size.height), CornerRadius(4.dp.toPx()))
                    // extremo izquierdo recto: la barra nace de la base
                    drawRect(color, Offset.Zero, Size(minOf(4.dp.toPx(), ancho), size.height))
                }
                Text(
                    f.n.toString(),
                    Modifier.width(36.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

/** Barras verticales por semana: altura proporcional; al tocar una barra se ve su detalle. */
@Composable
fun BarrasSemanales(semanas: List<SemanaConteo>, formato: (LocalDate) -> String = ::fechaDiaMes) {
    if (semanas.isEmpty()) return
    val mayor = maxOf(1, semanas.maxOf { it.n })
    val cada = (semanas.size + 7) / 8
    var elegida by remember { mutableStateOf<Int?>(null) }
    val color = colorGrafico()
    val linea = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth()) {
        Text(
            elegida?.let { semanas.getOrNull(it) }?.let { "${it.n} ${if (it.n == 1) "acción" else "acciones"} · semana del ${fecha(it.inicio)}" } ?: "Toca una barra para ver el detalle.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Canvas(
            Modifier.fillMaxWidth().height(176.dp).pointerInput(semanas) {
                detectTapGestures { p ->
                    val i = (p.x / (size.width.toFloat() / semanas.size)).toInt()
                    elegida = if (i in semanas.indices) i else null
                }
            },
        ) {
            val celda = size.width / semanas.size
            val hueco = 2.dp.toPx()
            for ((i, s) in semanas.withIndex()) {
                val x = i * celda + hueco / 2
                val ancho = minOf(celda - hueco, 40.dp.toPx())
                val xi = x + (celda - hueco - ancho) / 2
                if (s.n > 0) {
                    val alto = maxOf(3.dp.toPx(), size.height * s.n / mayor)
                    val a = if (elegida == i) 0.7f else 1f
                    drawRoundRect(color.copy(alpha = a), Offset(xi, size.height - alto), Size(ancho, alto), CornerRadius(4.dp.toPx()))
                    drawRect(color.copy(alpha = a), Offset(xi, size.height - minOf(alto, 4.dp.toPx())), Size(ancho, minOf(alto, 4.dp.toPx())))
                } else {
                    drawLine(linea, Offset(xi + ancho * 0.125f, size.height - 1f), Offset(xi + ancho * 0.875f, size.height - 1f), 2f)
                }
            }
            drawLine(linea, Offset(0f, size.height), Offset(size.width, size.height), 2f)
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            for ((i, s) in semanas.withIndex()) {
                Box(Modifier.weight(1f)) {
                    if (i % cada == 0) Text(formato(s.inicio), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
