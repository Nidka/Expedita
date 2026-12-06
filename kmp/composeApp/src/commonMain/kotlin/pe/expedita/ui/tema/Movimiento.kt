package pe.expedita.ui.tema

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import pe.expedita.ui.plataforma.prefiereReducirMovimiento

/**
 * Tokens de movimiento (design-system.md, «Movimiento»). Nada rebota y nada pasa de 300 ms.
 */
object Movimiento {
    /** Curva estándar: hover, presionar, plegar, fundidos. */
    val Estandar = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Curva de entrada: pantallas, paneles, diálogos. */
    val Entrada = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** Curva de salida. */
    val Salida = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val INSTANTE = 120
    const val CORTO = 200
    const val MEDIO = 280
    const val SALIDA = 200
}

/** Pulso corto (200 ms, curva estándar): plegar/desplegar, fundidos, filas que entran o salen. */
fun <T> tweenCorto(): TweenSpec<T> = tween(Movimiento.CORTO, easing = Movimiento.Estandar)

/** Pulso medio de entrada (280 ms, curva de entrada): pantallas, paneles, diálogos. */
fun <T> tweenMedio(): TweenSpec<T> = tween(Movimiento.MEDIO, easing = Movimiento.Entrada)

/** Pulso instantáneo (120 ms, curva estándar): hover, presionar, foco. */
fun <T> tweenInstante(): TweenSpec<T> = tween(Movimiento.INSTANTE, easing = Movimiento.Estandar)

/** Pulso de salida (200 ms, curva de salida). */
fun <T> tweenSalida(): TweenSpec<T> = tween(Movimiento.SALIDA, easing = Movimiento.Salida)

/**
 * True si hay que reducir el movimiento: lo elegido en Ajustes → Accesibilidad (Sí/No) o, con «Sistema», lo que pida el sistema
 * (en web, `prefers-reduced-motion: reduce`).
 * Con true, las transiciones usan solo fundidos.
 */
@Composable
fun reducirMovimiento(): Boolean {
    val sistema = remember { prefiereReducirMovimiento() }
    return when (LocalPreferenciasAccesibilidad.current.reducirMovimiento) {
        ReducirMovimiento.SI -> true
        ReducirMovimiento.NO -> false
        ReducirMovimiento.SISTEMA -> sistema
    }
}

// ---------------------------------------------------------------------------------------------
// Transiciones de entrada y salida. Todas reciben [reducido]: con true quedan en un fundido.
// ---------------------------------------------------------------------------------------------

/** Pantalla que entra: fundido + 8 dp hacia arriba. [desplazamientoPx] son los 8 dp en píxeles. */
fun entradaPagina(reducido: Boolean, desplazamientoPx: Int): EnterTransition =
    // Relevo («fade through»): la nueva pantalla espera a que la anterior se vaya, así nunca se ven las dos encimadas.
    if (reducido) fadeIn(androidx.compose.animation.core.tween(120, delayMillis = 60))
    else fadeIn(androidx.compose.animation.core.tween(210, delayMillis = 90, easing = Movimiento.Entrada)) +
        slideInVertically(androidx.compose.animation.core.tween(210, delayMillis = 90, easing = Movimiento.Entrada)) { desplazamientoPx }

/** Pantalla que sale: se desvanece muy rápido (90 ms) para dejar paso a la nueva. */
fun salidaPagina(): ExitTransition = fadeOut(androidx.compose.animation.core.tween(90, easing = Movimiento.Salida))

/** Panel lateral que entra desde la derecha. */
fun entradaPanel(reducido: Boolean): EnterTransition =
    if (reducido) fadeIn(tweenInstante()) else slideInHorizontally(tweenMedio()) { it } + fadeIn(tweenMedio())

/** Panel lateral que sale hacia la derecha. */
fun salidaPanel(reducido: Boolean): ExitTransition =
    if (reducido) fadeOut(tweenInstante()) else slideOutHorizontally(tweenSalida()) { it } + fadeOut(tweenSalida())

/** Diálogo que entra: fundido + escala 0.96 → 1. */
fun entradaDialogo(reducido: Boolean): EnterTransition =
    if (reducido) fadeIn(tweenInstante()) else fadeIn(tweenMedio()) + scaleIn(tweenMedio(), initialScale = 0.96f)

/** Diálogo que sale: fundido (y escala leve). */
fun salidaDialogo(reducido: Boolean): ExitTransition =
    if (reducido) fadeOut(tweenInstante()) else fadeOut(tweenSalida()) + scaleOut(tweenSalida(), targetScale = 0.96f)

/** Aviso inferior que entra: sube 16 dp ([desplazamientoPx]) con fundido. */
fun entradaAviso(reducido: Boolean, desplazamientoPx: Int): EnterTransition =
    if (reducido) fadeIn(tweenInstante()) else fadeIn(tweenMedio()) + slideInVertically(tweenMedio()) { desplazamientoPx }

/** Aviso inferior que sale: fundido (y baja un poco). */
fun salidaAviso(reducido: Boolean, desplazamientoPx: Int): ExitTransition =
    if (reducido) fadeOut(tweenInstante()) else fadeOut(tweenSalida()) + slideOutVertically(tweenSalida()) { desplazamientoPx }

/** Transiciones de cambio de pantalla ya resueltas con la densidad y la preferencia de movimiento. */
class TransicionesPagina(val entrada: EnterTransition, val salida: ExitTransition)

/** Transiciones de pantalla para el NavHost: fundido + 8 dp hacia arriba (solo fundido si se reduce el movimiento). */
@Composable
fun transicionesPagina(): TransicionesPagina {
    val reducido = reducirMovimiento()
    val px = with(LocalDensity.current) { dp8() }
    return remember(reducido, px) { TransicionesPagina(entradaPagina(reducido, px), salidaPagina()) }
}

private fun androidx.compose.ui.unit.Density.dp8(): Int = (8 * density).toInt()

private fun androidx.compose.ui.unit.Density.dp16(): Int = (16 * density).toInt()

/**
 * Muestra [contenido] con una animación de entrada la primera vez que se compone (los diálogos y avisos
 * no tienen "visible" propio). Úsalo dentro de `Dialog { }` o de un host de avisos.
 */
@Composable
fun AparecerAlEntrar(entrada: EnterTransition, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val estado = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(estado, modifier, enter = entrada, exit = ExitTransition.None) { contenido() }
}

/** Entrada de diálogo (fundido + escala 0.96) ya resuelta con la preferencia de movimiento. */
@Composable
fun AparecerDialogo(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) =
    AparecerAlEntrar(entradaDialogo(reducirMovimiento()), modifier, contenido)

/** Entrada de aviso inferior (sube 16 dp con fundido). */
@Composable
fun AparecerAviso(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val px = with(LocalDensity.current) { dp16() }
    AparecerAlEntrar(entradaAviso(reducirMovimiento(), px), modifier, contenido)
}

/**
 * Número que cambia con un desplazamiento vertical (200 ms): sube si crece, baja si decrece.
 * Con movimiento reducido, solo se funde. Para contadores e insignias.
 */
@Composable
fun NumeroAnimado(valor: Int, modifier: Modifier = Modifier, contenido: @Composable (Int) -> Unit) {
    val reducido = reducirMovimiento()
    AnimatedContent(
        valor,
        modifier,
        transitionSpec = {
            if (reducido) {
                fadeIn(tweenInstante()) togetherWith fadeOut(tweenInstante())
            } else {
                val sube = targetState > initialState
                (fadeIn(tweenCorto()) + slideInVertically(tweenCorto()) { if (sube) it / 2 else -it / 2 }) togetherWith
                    (fadeOut(tweenCorto()) + slideOutVertically(tweenCorto()) { if (sube) -it / 2 else it / 2 }) using SizeTransform(clip = false)
            }
        },
        label = "numero",
    ) { v -> contenido(v) }
}

/**
 * Al presionar, el elemento se encoge a 0.98 en 120 ms (nada si se reduce el movimiento). Observa los toques sin
 * consumirlos: ponlo antes de `clickable` o en el modificador de un botón.
 */
fun Modifier.presionable(): Modifier = composed {
    val reducido = reducirMovimiento()
    var presionado by remember { mutableStateOf(false) }
    val escala by animateFloatAsState(if (presionado && !reducido) 0.98f else 1f, tweenInstante(), label = "presion")
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val evento = awaitPointerEvent(PointerEventPass.Initial)
                    presionado = evento.changes.any { it.pressed }
                }
            }
        }
        .graphicsLayer { scaleX = escala; scaleY = escala }
}

/** Plegar/desplegar (200 ms): crece en vertical con fundido; con movimiento reducido, solo fundido. */
@Composable
fun entradaPliegue(): EnterTransition =
    if (reducirMovimiento()) fadeIn(tweenInstante()) else fadeIn(tweenCorto()) + androidx.compose.animation.expandVertically(tweenCorto())

@Composable
fun salidaPliegue(): ExitTransition =
    if (reducirMovimiento()) fadeOut(tweenInstante()) else fadeOut(tweenCorto()) + androidx.compose.animation.shrinkVertically(tweenCorto())

/** Marca de sesión: la cascada de entrada de Hoy se muestra solo la primera vez que se abre la pantalla en esta sesión. */
object CascadaEntrada {
    var hoyMostrada: Boolean = false
}

/**
 * Entrada en cascada: el bloque [indice] aparece con fundido + 8 dp hacia arriba, 40 ms después del anterior.
 * Con [animar] en false (ya se mostró en esta sesión) o con movimiento reducido, aparece de golpe.
 */
@Composable
fun EntradaEscalonada(indice: Int, animar: Boolean, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val reducido = reducirMovimiento()
    val activo = animar && !reducido
    val estado = remember { MutableTransitionState(!activo) }
    if (activo) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(indice.coerceAtMost(5) * 40L)
            estado.targetState = true
        }
    }
    val px = with(LocalDensity.current) { dp8() }
    AnimatedVisibility(
        estado,
        modifier,
        enter = fadeIn(tweenCorto()) + slideInVertically(tweenCorto()) { px },
        exit = ExitTransition.None,
    ) { contenido() }
}
