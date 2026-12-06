package pe.expedita.ui.componentes

import pe.expedita.ui.tema.SuperficieTinta
import pe.expedita.ui.tema.fondoBandaTinta
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.Datos
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.Movimiento
import pe.expedita.ui.tema.reducirMovimiento
import pe.expedita.ui.tema.tweenMedio

// =============================================================================================
// Componentes con vida (design-system.md, «Vida y guía»). Todos respetan reducirMovimiento().
// =============================================================================================

/** Progreso del día: anillo Tinta sobre Línea con «hechos/total» al centro. Anima al cambiar (280 ms). */
@Composable
fun AnilloProgreso(hechos: Int, total: Int, tamaño: Dp = 48.dp, etiqueta: String? = null, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    val reducido = reducirMovimiento()
    val meta = if (total <= 0) 0f else (hechos.toFloat() / total).coerceIn(0f, 1f)
    val avance by animateFloatAsState(meta, if (reducido) tween(0) else tweenMedio(), label = "anillo")
    val descripcion = "${etiqueta ?: "Progreso"}: $hechos de $total hechos"
    Box(modifier.size(tamaño).semantics(mergeDescendants = true) { contentDescription = descripcion }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val trazo = size.minDimension * 0.11f
            val lado = size.minDimension - trazo
            val origen = Offset(trazo / 2, trazo / 2)
            drawArc(x.linea, 0f, 360f, false, origen, Size(lado, lado), style = Stroke(trazo))
            if (avance > 0f) drawArc(x.tinta, -90f, 360f * avance, false, origen, Size(lado, lado), style = Stroke(trazo, cap = StrokeCap.Round))
        }
        Text(
            "$hechos/$total",
            Modifier.clearAndSetSemantics { },
            style = ExpeditaTema.mono.copy(fontSize = (tamaño.value * 0.26f).sp, fontWeight = FontWeight.Medium),
            color = x.tinta,
        )
    }
}

/**
 * Mini barras de carga por día (una por cada elemento de [cargas]); Lacre si ese día hay vencidos.
 * Se alinea con la franja de la semana cuando tiene siete elementos (mismo reparto de ancho y 6 dp de separación).
 */
@Composable
fun BarrasSemana(cargas: List<Int>, vencidos: List<Boolean>, modifier: Modifier = Modifier, alto: Dp = 16.dp) {
    val x = ExpeditaTema.colores
    val maximo = (cargas.maxOrNull() ?: 0).coerceAtLeast(1)
    val descripcion = "Carga por día: " + cargas.joinToString(", ")
    Row(
        modifier.fillMaxWidth().height(alto).semantics { contentDescription = descripcion },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        cargas.forEachIndexed { i, c ->
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                val relleno = if (c == 0) 0.08f else (c.toFloat() / maximo).coerceIn(0.2f, 1f)
                val color = if (vencidos.getOrElse(i) { false }) x.lacre else if (c == 0) x.linea else x.grafito.copy(alpha = 0.55f)
                Box(Modifier.width(14.dp).fillMaxHeight(relleno).clip(RoundedCornerShape(3.dp)).background(color))
            }
        }
    }
}

/** Tendencia mínima: línea de [valores] sin ejes, con el último punto marcado. */
@Composable
fun Sparkline(valores: List<Int>, modifier: Modifier = Modifier, color: Color = ExpeditaTema.colores.sello, etiqueta: String = "Tendencia") {
    val descripcion = "$etiqueta: " + valores.joinToString(", ")
    Canvas(modifier.fillMaxWidth().height(28.dp).semantics { contentDescription = descripcion }) {
        if (valores.size < 2) return@Canvas
        val maximo = valores.max().coerceAtLeast(1).toFloat()
        val minimo = valores.min().toFloat()
        val rango = (maximo - minimo).coerceAtLeast(1f)
        val margen = 3.dp.toPx()
        val paso = (size.width - 2 * margen) / (valores.size - 1)
        fun punto(i: Int) = Offset(margen + paso * i, margen + (size.height - 2 * margen) * (1f - (valores[i] - minimo) / rango))
        val ruta = Path()
        valores.indices.forEach { i -> val p = punto(i); if (i == 0) ruta.moveTo(p.x, p.y) else ruta.lineTo(p.x, p.y) }
        drawPath(ruta, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 2.5.dp.toPx(), punto(valores.lastIndex))
    }
}

/** Check que se dibuja con un trazo animado de 280 ms al hacerse [visible] (de golpe si se reduce el movimiento). */
@Composable
fun CheckAnimado(visible: Boolean, modifier: Modifier = Modifier, tamaño: Dp = 20.dp, color: Color = ExpeditaTema.colores.musgo) {
    val reducido = reducirMovimiento()
    val progreso = remember { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(visible, reducido) {
        if (!visible) progreso.snapTo(0f)
        else if (reducido) progreso.snapTo(1f)
        else progreso.animateTo(1f, tween(Movimiento.MEDIO, easing = Movimiento.Estandar))
    }
    Canvas(modifier.size(tamaño).clearAndSetSemantics { }) {
        val ruta = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.82f, size.height * 0.28f)
        }
        val medidor = PathMeasure().apply { setPath(ruta, false) }
        val parcial = Path()
        medidor.getSegment(0f, medidor.length * progreso.value, parcial, true)
        drawPath(parcial, color, style = Stroke(size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Estado sereno cuando no queda nada urgente: check dibujado y frase en serif. Sin confeti. */
@Composable
fun TodoAlDia(modifier: Modifier = Modifier, titulo: String = "Todo al día.", detalle: String = "Buen trabajo.") {
    val x = ExpeditaTema.colores
    BandaOndas(
        x.hoja,
        modifier.fillMaxWidth().border(1.dp, x.linea, MaterialTheme.shapes.large),
        colorOndas = x.grafito.copy(alpha = .4f),
        intensidad = IntensidadOndas.SUTIL,
        forma = MaterialTheme.shapes.large,
    ) {
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) { contentDescription = "$titulo $detalle" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CheckAnimado(true, tamaño = 28.dp)
        Column {
            Text(titulo, style = MaterialTheme.typography.titleLarge.copy(fontFamily = ExpeditaTema.serif), color = x.textoCuerpo)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = x.grafito)
        }
    }
    }
}

/** Punto Sello de «nuevo»: dos pulsos suaves y queda quieto (quieto desde el inicio si se reduce el movimiento). */
@Composable
fun PuntoNuevo(modifier: Modifier = Modifier) {
    val reducido = reducirMovimiento()
    val opacidad = remember { Animatable(1f) }
    LaunchedEffect(reducido) {
        if (reducido) return@LaunchedEffect
        repeat(2) {
            opacidad.animateTo(0.3f, tween(600, easing = Movimiento.Estandar))
            opacidad.animateTo(1f, tween(600, easing = Movimiento.Estandar))
        }
    }
    Box(
        modifier.size(8.dp).alpha(opacidad.value).clip(CircleShape).background(ExpeditaTema.colores.sello)
            .semantics { contentDescription = "Nuevo" },
    )
}

private val TONOS_INICIALES = listOf(
    Color(0xFF5B6B7F), Color(0xFF6B5B7F), Color(0xFF4F7A68), Color(0xFF7F6B52), Color(0xFF7F5B66), Color(0xFF4F7480),
)

/** Círculo con las iniciales de [nombre]; el tono sale del nombre (6 tonos apagados), así una persona siempre luce igual. */
@Composable
fun Iniciales(nombre: String, modifier: Modifier = Modifier, tamaño: Dp = 28.dp) {
    val palabras = nombre.trim().split(' ').filter { it.isNotEmpty() }
    val texto = when {
        palabras.isEmpty() -> "?"
        palabras.size == 1 -> palabras[0].take(1)
        else -> palabras[0].take(1) + palabras[1].take(1)
    }.uppercase()
    val tono = TONOS_INICIALES[(nombre.trim().lowercase().fold(0) { h, c -> (h * 31 + c.code) and 0x7fffffff }) % TONOS_INICIALES.size]
    Box(
        modifier.size(tamaño).clip(CircleShape).background(tono).semantics { contentDescription = nombre },
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelSmall.copy(fontSize = (tamaño.value * 0.38f).sp, fontWeight = FontWeight.SemiBold), color = Color.White)
    }
}

/** Tooltip con [texto] y el [atajo] opcional, tras 400 ms de puntero encima. Solo con puntero: en celular no estorba. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConTooltip(texto: String, atajo: String? = null, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val estado = rememberTooltipState()
    val fuente = remember { MutableInteractionSource() }
    val encima by fuente.collectIsHoveredAsState()
    LaunchedEffect(encima) {
        if (encima) { delay(400); estado.show() } else estado.dismiss()
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(androidx.compose.material3.TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(texto, style = MaterialTheme.typography.labelMedium)
                    if (atajo != null) {
                        Text(
                            atajo,
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
                            style = ExpeditaTema.mono.copy(fontSize = 11.sp),
                        )
                    }
                }
            }
        },
        state = estado,
        modifier = modifier.hoverable(fuente),
        enableUserInput = false,
        content = contenido,
    )
}

/** Barra de 2 dp en Sello, indeterminada, para «sincronizando/guardando». Reserva su alto para no mover el contenido. */
@Composable
fun BarraProgresoFina(activa: Boolean, modifier: Modifier = Modifier) {
    val reducido = reducirMovimiento()
    val x = ExpeditaTema.colores
    Box(modifier.fillMaxWidth().height(2.dp).semantics { if (activa) contentDescription = "Sincronizando" }) {
        AnimatedVisibility(activa, enter = fadeIn(tween(Movimiento.CORTO)), exit = fadeOut(tween(Movimiento.CORTO))) {
            if (reducido) {
                Box(Modifier.fillMaxSize().background(x.sello.copy(alpha = 0.6f)))
            } else {
                val t = rememberInfiniteTransition(label = "barra-fina")
                val pos by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "pos")
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        val ancho = size.width * 0.3f
                        val inicio = -ancho + (size.width + ancho) * pos
                        drawRect(x.sello, Offset(inicio, 0f), Size(ancho, size.height))
                    },
                )
            }
        }
    }
}

// =============================================================================================
// Esqueletos de carga: misma forma que el contenido, brillo suave de 1.4 s (estático si se reduce el movimiento).
// =============================================================================================

/** True si la carga ya dura más de 150 ms: antes no se muestra nada para evitar el parpadeo. */
@Composable
fun rememberMostrarCarga(cargando: Boolean, retrasoMs: Long = 150): Boolean {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(cargando) {
        if (cargando) { delay(retrasoMs); visible = true } else visible = false
    }
    return cargando && visible
}

/**
 * Muestra [esqueleto] si [cargando] dura más de 150 ms y [contenido] al terminar, con fundido de 200 ms.
 */
@Composable
fun ConEsqueleto(cargando: Boolean, esqueleto: @Composable () -> Unit, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val mostrar = rememberMostrarCarga(cargando)
    Crossfade(if (!cargando) 2 else if (mostrar) 1 else 0, modifier, animationSpec = tween(Movimiento.CORTO), label = "esqueleto") { fase ->
        when (fase) {
            0 -> Spacer(Modifier.fillMaxSize())
            1 -> esqueleto()
            else -> contenido()
        }
    }
}

/** Color de las piezas del esqueleto, con brillo de 1.4 s. Un solo reloj por esqueleto. */
@Composable
private fun rememberColorEsqueleto(): Color {
    val reducido = reducirMovimiento()
    val t = rememberInfiniteTransition(label = "esqueleto")
    val brillo by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1400, easing = Movimiento.Estandar), RepeatMode.Reverse), label = "brillo")
    return MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (reducido) 0.7f else brillo)
}

@Composable
private fun Pieza(color: Color, modifier: Modifier = Modifier, ancho: Float? = 1f, alto: Dp = 12.dp, forma: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.extraSmall) {
    val m = if (ancho != null) modifier.fillMaxWidth(ancho) else modifier
    Box(m.height(alto).clip(forma).background(color))
}

@Composable
private fun Esqueleto(descripcion: String, modifier: Modifier, contenido: @Composable (Color) -> Unit) {
    val color = rememberColorEsqueleto()
    Box(modifier.semantics { contentDescription = descripcion }) { contenido(color) }
}

@Composable
private fun FilaEsqueleto(color: Color, conEstado: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (conEstado) Pieza(color, Modifier.width(96.dp), null, 20.dp, RoundedCornerShape(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pieza(color, ancho = 0.55f, alto = 14.dp)
            Pieza(color, ancho = 0.35f, alto = 10.dp)
        }
    }
}

/** Lista: [filas] filas con estado, título y línea secundaria, separadas por línea fina. */
@Composable
fun EsqueletoLista(filas: Int = 6, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    Esqueleto("Cargando la lista", modifier.fillMaxWidth()) { c ->
        Column(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).border(1.dp, x.linea, MaterialTheme.shapes.large),
        ) {
            repeat(filas) { i ->
                FilaEsqueleto(c)
                if (i < filas - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(x.linea))
            }
        }
    }
}

/** Hoy: encabezado, captura, franja de 7 días, 3 filas y tarjetas laterales. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EsqueletoHoy(modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    Esqueleto("Cargando tu día", modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp)) { c ->
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Pieza(c, ancho = 0.12f, alto = 10.dp)
                Pieza(c, ancho = 0.4f, alto = 30.dp)
                Pieza(c, ancho = 0.3f, alto = 14.dp)
            }
            Pieza(c, alto = 52.dp, forma = MaterialTheme.shapes.large)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(Modifier.widthIn(min = 280.dp).weight(2f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Pieza(c, ancho = 0.25f, alto = 16.dp)
                    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).border(1.dp, x.linea, MaterialTheme.shapes.large)) {
                        repeat(3) { i -> FilaEsqueleto(c); if (i < 2) Box(Modifier.fillMaxWidth().height(1.dp).background(x.linea)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(7) { Pieza(c, Modifier.weight(1f), alto = 76.dp, forma = RoundedCornerShape(10.dp)) }
                    }
                }
                Column(Modifier.widthIn(min = 240.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Pieza(c, ancho = 0.5f, alto = 16.dp)
                    Pieza(c, alto = 120.dp, forma = MaterialTheme.shapes.large)
                    Pieza(c, ancho = 0.5f, alto = 16.dp)
                    Pieza(c, alto = 72.dp, forma = MaterialTheme.shapes.large)
                }
            }
        }
    }
}

/** Ficha: cabecera, pestañas y tres bloques. */
@Composable
fun EsqueletoFicha(modifier: Modifier = Modifier) {
    Esqueleto("Cargando el expediente", modifier.fillMaxWidth().padding(24.dp)) { c ->
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Pieza(c, ancho = 0.5f, alto = 28.dp)
                Pieza(c, ancho = 0.3f, alto = 14.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { Pieza(c, Modifier.width(72.dp), null, 22.dp, RoundedCornerShape(11.dp)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                repeat(4) { Pieza(c, Modifier.width(72.dp), null, 16.dp) }
            }
            repeat(3) { Pieza(c, alto = 96.dp, forma = MaterialTheme.shapes.large) }
        }
    }
}

/** Agenda: encabezado y rejilla de 5 semanas por 7 días. */
@Composable
fun EsqueletoAgenda(modifier: Modifier = Modifier) {
    Esqueleto("Cargando la agenda", modifier.fillMaxWidth().padding(24.dp)) { c ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Pieza(c, Modifier.width(160.dp), null, 28.dp)
                Pieza(c, Modifier.width(80.dp), null, 32.dp, MaterialTheme.shapes.small)
            }
            repeat(5) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(7) { Pieza(c, Modifier.weight(1f), alto = 88.dp, forma = MaterialTheme.shapes.small) }
                }
            }
        }
    }
}

/** Panel: cinco tarjetas de métrica y un gráfico. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EsqueletoPanel(modifier: Modifier = Modifier) {
    Esqueleto("Cargando el panel", modifier.fillMaxWidth().padding(24.dp)) { c ->
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Pieza(c, ancho = 0.2f, alto = 30.dp)
                Pieza(c, ancho = 0.35f, alto = 14.dp)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(5) { Pieza(c, Modifier.widthIn(min = 150.dp, max = 220.dp).weight(1f), null, 112.dp, MaterialTheme.shapes.medium) }
            }
            Pieza(c, ancho = 0.3f, alto = 18.dp)
            Pieza(c, alto = 200.dp, forma = MaterialTheme.shapes.large)
        }
    }
}

// =============================================================================================
// «Tu semana» (Hoy los lunes y Panel): resumen con datos del propio estudio.
// =============================================================================================

/** Resumen de siete días terminados en [hasta]. [porDia] tiene siete cifras, de la más antigua a la más reciente. */
class ResumenSemana(val aTiempo: Int, val vencidos: Int, val audiencias: Int, val porDia: List<Int>)

fun resumenSemana(d: Datos, hasta: LocalDate): ResumenSemana {
    val desde = sumarDias(hasta, -6)
    val porDia = IntArray(7)
    var aTiempo = 0
    var vencidos = 0
    for (n in d.notificaciones) {
        val v = n.vencimiento
        val a = n.atendidaEn
        if (n.estado == EstadoNotificacion.ATENDIDA && a != null && a >= desde && a <= hasta) {
            porDia[diferenciaDias(desde, a)]++
            if (v == null || a <= v) aTiempo++ else vencidos++
        } else if (n.estado == EstadoNotificacion.PENDIENTE && v != null && v >= desde && v <= hasta && v < d.hoy) {
            vencidos++
        }
    }
    val audiencias = d.audiencias.count { it.estado == EstadoAudiencia.REALIZADA && it.fecha >= desde && it.fecha <= hasta }
    return ResumenSemana(aTiempo, vencidos, audiencias, porDia.toList())
}

/** Tarjeta «Tu semana»: «Cumpliste N plazos a tiempo · 0 vencidos · 3 audiencias» y mini gráfico por día. */
@Composable
fun TuSemana(d: Datos, hasta: LocalDate, modifier: Modifier = Modifier, alDescartar: (() -> Unit)? = null) {
    val x = ExpeditaTema.colores
    val r = remember(d.notificaciones, d.audiencias, hasta) { resumenSemana(d, hasta) }
    BandaOndas(x.fondoBandaTinta, modifier.fillMaxWidth(), intensidad = IntensidadOndas.SUTIL, forma = MaterialTheme.shapes.large) {
    SuperficieTinta {
    val x = ExpeditaTema.colores
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tu semana", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontFamily = ExpeditaTema.serif))
            if (alDescartar != null) BotonTexto("Descartar", alDescartar)
        }
        Text(
            "Cumpliste ${r.aTiempo} ${if (r.aTiempo == 1) "plazo" else "plazos"} a tiempo · ${r.vencidos} ${if (r.vencidos == 1) "vencido" else "vencidos"} · ${r.audiencias} ${if (r.audiencias == 1) "audiencia" else "audiencias"}",
            style = MaterialTheme.typography.bodyMedium,
            color = x.textoCuerpo,
        )
        BarrasSemana(r.porDia, List(7) { false }, alto = 36.dp)
    }
    }
    }
}
