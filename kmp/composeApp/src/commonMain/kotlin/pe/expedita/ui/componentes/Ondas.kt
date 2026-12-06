package pe.expedita.ui.componentes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import pe.expedita.ui.tema.reducirMovimiento
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Intensidad de las ondas de tinta. Grosores en dp: [grosorMin] es el de las cintas finas (firme, nunca pixelado) y
 * [grosorMax] el que alcanzan las cintas gruesas en su punto más ancho.
 */
enum class IntensidadOndas(
    val cintas: Int, val grosorMin: Float, val grosorMax: Float,
    val opacidadBorde: Float, val opacidadCentro: Float, val amplitud: Float, val semilla: Float,
) {
    /** Trazo de pluma: unas cintas se hinchan con calma, otras quedan finas pero firmes. */
    SUTIL(14, 2.0f, 10f, .24f, .72f, 28f, 0f),
    /** Cintas: menos y con contrastes fuertes; algunas muy gruesas en medio, como pinceladas. */
    MARCADA(12, 2.4f, 16f, .26f, .8f, 30f, .4f),
    /** Seda (como la cabecera de Word): cintas de hilos que se tuercen, se juntan y se abren como tela. La recomendada. */
    SEDA(0, 1.4f, 2.8f, 0f, 0f, 0f, 0f),
}

/** Una cinta de seda sobre el lienzo de referencia 1200 × 260. */
private class CintaSeda(
    val y0: Float, val amp: Float, val frec: Float, val fase: Float, val anchoMax: Float,
    val vueltas: Float, val faseGiro: Float, val hilos: Int, val centro: Float, val acento: Boolean, val opacidad: Float,
)

private val CINTAS_SEDA = listOf(
    CintaSeda(.62f, 70f, .9f, .3f, 62f, 1.15f, .6f, 28, .72f, false, .55f),
    CintaSeda(.38f, 55f, 1.1f, 2.1f, 44f, 1.6f, 2.0f, 22, .58f, true, .45f),
    CintaSeda(.80f, 40f, .7f, 4.0f, 30f, .9f, 1.1f, 16, .86f, false, .35f),
)

/**
 * Ondas de tinta: cintas orgánicas e irregulares; cada una se hincha en un punto distinto, con su propio recorrido,
 * y ninguna baja de [IntensidadOndas.grosorMin] dp. Se dibujan sobre un lienzo de referencia de 1200 × 260 y se escalan al tamaño real.
 * Se desplazan muy lento (un ciclo cada 60 s); con «reducir movimiento» quedan quietas.
 */
@Composable
fun OndasTinta(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFC9D3E6),
    intensidad: IntensidadOndas = IntensidadOndas.MARCADA,
    /** Color de la cinta de acento (solo en [IntensidadOndas.SEDA]). */
    acento: Color = Color(0xFF8FA8D8),
) {
    val quieto = reducirMovimiento()
    val fase = if (quieto) 0f else {
        val t = rememberInfiniteTransition(label = "ondas")
        t.animateFloat(
            0f, (2 * PI).toFloat(),
            infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart),
            label = "fase",
        ).value
    }
    Canvas(modifier) {
        if (intensidad == IntensidadOndas.SEDA) dibujarSeda(color, acento, fase) else dibujarCintas(color, intensidad, fase)
    }
}

/**
 * Seda: cada cinta sigue una curva central; sus hilos se reparten a lo ancho y el ancho se multiplica por cos(giro),
 * así la cinta se tuerce y los hilos se juntan donde gira. Un velo suave entre los bordes le da cuerpo de tela.
 * Los hilos van en dp (1,4 a 2,8): firmes, nunca pixelados.
 */
private fun DrawScope.dibujarSeda(color: Color, acento: Color, fase: Float) {
    val w = 1200f
    val h = 260f
    val escala = max(size.width / w, size.height / h)
    val dx = (size.width - w * escala) / 2f
    val dy = (size.height - h * escala) / 2f
    val paso = 6f
    val puntos = (w / paso).toInt() + 1
    val yc = FloatArray(puntos)
    val ancho = FloatArray(puntos)
    val coseno = FloatArray(puntos)
    val grosores = floatArrayOf(2.8f, 1.4f, 1.8f, 1.4f, 1.8f, 1.4f, 1.8f)
    for ((n, c) in CINTAS_SEDA.withIndex()) {
        val col = if (c.acento) acento else color
        val ph = c.fase + fase
        val pg = c.faseGiro + fase * (.6f + .2f * n)
        for (p in 0 until puntos) {
            val u = p * paso / w
            yc[p] = h * c.y0 + c.amp * sin(u * c.frec * 2 * PI + ph).toFloat() + c.amp * .3f * sin(u * c.frec * 4.3 * PI + ph * 1.3).toFloat()
            val d = (u - c.centro) / .32f
            ancho[p] = c.anchoMax * (.25f + .75f * exp(-d * d))
            coseno[p] = kotlin.math.cos(u * c.vueltas * 2 * PI + pg).toFloat()
        }
        // Cuerpo de la cinta.
        val cuerpo = Path()
        for (p in 0 until puntos) {
            val x = dx + p * paso * escala
            val y = dy + (yc[p] - ancho[p] * kotlin.math.abs(coseno[p])) * escala
            if (p == 0) cuerpo.moveTo(x, y) else cuerpo.lineTo(x, y)
        }
        for (p in puntos - 1 downTo 0) cuerpo.lineTo(dx + p * paso * escala, dy + (yc[p] + ancho[p] * kotlin.math.abs(coseno[p])) * escala)
        cuerpo.close()
        drawPath(cuerpo, col.copy(alpha = col.alpha * c.opacidad * .16f))
        // Hilos.
        for (k in 0 until c.hilos) {
            val s = k / (c.hilos - 1f) * 2f - 1f
            val hilo = Path()
            for (p in 0 until puntos) {
                val x = dx + p * paso * escala
                val y = dy + (yc[p] + s * ancho[p] * coseno[p]) * escala
                if (p == 0) hilo.moveTo(x, y) else hilo.lineTo(x, y)
            }
            val a = c.opacidad * (1f - .55f * kotlin.math.abs(s))
            drawPath(
                hilo, col.copy(alpha = col.alpha * a),
                style = androidx.compose.ui.graphics.drawscope.Stroke(grosores[k % grosores.size] * density, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
    }
}

/** Pseudoazar estable: el mismo número para la misma cinta, así el dibujo no cambia entre recomposiciones. */
private fun azar(i: Int, k: Int): Float {
    val v = sin(i * 12.9898 + k * 78.233) * 43758.5453
    return (v - floor(v)).toFloat()
}

private fun DrawScope.dibujarCintas(color: Color, k: IntensidadOndas, fase: Float) {
    val w = 1200f
    val h = 260f
    // Cubrir el área (como «slice»): escala uniforme y centrado.
    val escala = max(size.width / w, size.height / h)
    val dx = (size.width - w * escala) / 2f
    val dy = (size.height - h * escala) / 2f
    val frec = 1.6f
    val paso = 6f
    val n = k.cintas
    // El grosor va en dp (no se encoge con el lienzo); aquí se pasa a unidades del lienzo de referencia.
    val dpAUnidad = density / escala
    val arriba = FloatArray(((w / paso).toInt() + 1) * 2)
    val abajo = FloatArray(arriba.size)
    for (i in 0 until n) {
        val t = i / (n - 1f)
        // Las cintas van juntas, en un haz por la franja central.
        val y0 = h * (.22f + .56f * t)
        val a = k.amplitud * (.6f + .8f * sin(t * PI).toFloat())
        val ph = k.semilla + t * 2.2f + fase
        val r1 = azar(i, 1); val r2 = azar(i, 2); val r3 = azar(i, 3); val r4 = azar(i, 4); val r5 = azar(i, 5)
        // Carácter de la cinta: gruesa (se hincha mucho en un punto), media o fina pero firme.
        val tope: Float; val opFactor: Float
        when {
            r1 > .62f -> { tope = k.grosorMax; opFactor = .85f }
            r1 > .3f -> { tope = k.grosorMax * .5f; opFactor = 1f }
            else -> { tope = k.grosorMin * 1.7f; opFactor = 1f }
        }
        // Dónde se hincha (hacia la mitad derecha, lejos del texto) y cuánto se extiende; respira un poco con la fase.
        val centro = .42f + .48f * r2 + .04f * sin(fase + i).toFloat()
        val ancho = .14f + .2f * r3
        val f3 = 2.5f + 2f * r4
        val ph3 = r5 * 6.283f + fase * .7f
        var j = 0
        var x = 0f
        while (x <= w) {
            val u = x / w
            val y = y0 + a * sin(u * frec * 2 * PI + ph).toFloat() +
                a * .35f * sin(u * frec * 5.1 * PI + ph * 1.7).toFloat() +
                a * .2f * sin(u * f3 * 2 * PI + ph3).toFloat()
            val d = (u - centro) / ancho
            val envolvente = exp(-d * d)
            val vibra = .78f + .22f * sin(u * (3 + 3 * r4) * 2 * PI + i).toFloat()
            val borde = max(.7f, min(1f, min(u / .06f, (1 - u) / .06f)))
            val g = (k.grosorMin + (tope - k.grosorMin) * envolvente * vibra) * borde * dpAUnidad
            arriba[j] = x; arriba[j + 1] = y - g / 2
            abajo[j] = x; abajo[j + 1] = y + g / 2
            j += 2; x += paso
        }
        val p = Path()
        p.moveTo(dx + arriba[0] * escala, dy + arriba[1] * escala)
        var q = 2
        while (q < j) { p.lineTo(dx + arriba[q] * escala, dy + arriba[q + 1] * escala); q += 2 }
        q = j - 2
        while (q >= 0) { p.lineTo(dx + abajo[q] * escala, dy + abajo[q + 1] * escala); q -= 2 }
        p.close()
        val op = (k.opacidadBorde + (k.opacidadCentro - k.opacidadBorde) * sin(t * PI).toFloat()) * opFactor
        drawPath(p, color.copy(alpha = color.alpha * op))
    }
}

/**
 * Banda con ondas: fondo [fondo], cintas a la derecha y un velo del lado del texto para que se lea sin esfuerzo.
 * Úsala con tinta (saludo de Hoy, Acceso, «Tu semana») o en claro (estados «Todo al día»).
 */
@Composable
fun BandaOndas(
    fondo: Color,
    modifier: Modifier = Modifier,
    colorOndas: Color = Color(0xFFC9D3E6),
    intensidad: IntensidadOndas = IntensidadOndas.MARCADA,
    colorAcento: Color = Color(0xFF8FA8D8),
    forma: Shape = RectangleShape,
    contenido: @Composable BoxScope.() -> Unit,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.clip(forma).background(fondo)) {
        // En pantallas angostas el texto ocupa casi todo el ancho: el velo cubre más y las ondas quedan como textura al fondo.
        val angosto = maxWidth < 600.dp
        OndasTinta(Modifier.matchParentSize(), if (angosto) colorOndas.copy(alpha = colorOndas.alpha * .7f) else colorOndas, intensidad, colorAcento)
        Box(
            Modifier.matchParentSize().background(
                if (angosto) Brush.horizontalGradient(0f to fondo.copy(alpha = .92f), .7f to fondo.copy(alpha = .75f), 1f to fondo.copy(alpha = .1f))
                else Brush.horizontalGradient(0f to fondo, .30f to fondo.copy(alpha = .9f), .55f to fondo.copy(alpha = 0f), .78f to fondo.copy(alpha = 0f), 1f to fondo.copy(alpha = .45f))
            )
        )
        contenido()
    }
}
