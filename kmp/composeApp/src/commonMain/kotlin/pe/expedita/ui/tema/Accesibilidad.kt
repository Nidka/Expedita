package pe.expedita.ui.tema

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.expedita.infrastructure.almacenLocalPlataforma

/** Elección de tema: seguir al sistema, o claro / oscuro fijo. */
enum class TemaElegido(val texto: String) { SISTEMA("Sistema"), CLARO("Claro"), OSCURO("Oscuro") }

/** Reducir movimiento: según el sistema, siempre o nunca. */
enum class ReducirMovimiento(val texto: String) { SISTEMA("Sistema"), SI("Sí"), NO("No") }

/** Espaciado de filas: cómodo (por defecto) o compacto (−25 %, solo escritorio). */
enum class Espaciado(val texto: String) { COMODO("Cómodo"), COMPACTO("Compacto") }

/** Tamaños de texto disponibles (escala sobre la del sistema). */
val ESCALAS_TEXTO = listOf(0.9f, 1.0f, 1.15f, 1.3f)

fun textoEscalaEn(e: Float): String = "${(e * 100f + 0.5f).toInt()} %"

/** Preferencias de accesibilidad (design-system.md, «Accesibilidad»). Se guardan en el dispositivo. */
@Immutable
data class PreferenciasAccesibilidad(
    val textoEscala: Float = 1.0f,
    val tema: TemaElegido = TemaElegido.SISTEMA,
    val contrasteAlto: Boolean = false,
    val reducirMovimiento: ReducirMovimiento = ReducirMovimiento.SISTEMA,
    val espaciado: Espaciado = Espaciado.COMODO,
    val subrayarEnlaces: Boolean = false,
    val objetivosGrandes: Boolean = false,
)

/** Preferencias vigentes. Se proveen en `App`. */
val LocalPreferenciasAccesibilidad = compositionLocalOf { PreferenciasAccesibilidad() }

/** Cambia las preferencias: las aplica al instante y las guarda en el dispositivo. */
val LocalCambiarPreferencias = staticCompositionLocalOf<(PreferenciasAccesibilidad) -> Unit> { {} }

private const val CLAVE_PREFERENCIAS = "expedita.accesibilidad"

/** Lee las preferencias guardadas (o las predeterminadas). Formato simple `clave=valor;…`. */
fun cargarPreferenciasAccesibilidad(): PreferenciasAccesibilidad {
    val crudo = leerPrefLocal(CLAVE_PREFERENCIAS) ?: return PreferenciasAccesibilidad()
    val m = crudo.split(';').mapNotNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
    val base = PreferenciasAccesibilidad()
    return PreferenciasAccesibilidad(
        textoEscala = m["texto"]?.toFloatOrNull()?.takeIf { it in ESCALAS_TEXTO } ?: base.textoEscala,
        tema = m["tema"]?.let { v -> TemaElegido.entries.firstOrNull { it.name == v } } ?: base.tema,
        contrasteAlto = m["contraste"] == "1",
        reducirMovimiento = m["movimiento"]?.let { v -> ReducirMovimiento.entries.firstOrNull { it.name == v } } ?: base.reducirMovimiento,
        espaciado = m["espaciado"]?.let { v -> Espaciado.entries.firstOrNull { it.name == v } } ?: base.espaciado,
        subrayarEnlaces = m["enlaces"] == "1",
        objetivosGrandes = m["objetivos"] == "1",
    )
}

fun guardarPreferenciasAccesibilidad(p: PreferenciasAccesibilidad) {
    val s = listOf(
        "texto=${p.textoEscala}",
        "tema=${p.tema.name}",
        "contraste=${if (p.contrasteAlto) 1 else 0}",
        "movimiento=${p.reducirMovimiento.name}",
        "espaciado=${p.espaciado.name}",
        "enlaces=${if (p.subrayarEnlaces) 1 else 0}",
        "objetivos=${if (p.objetivosGrandes) 1 else 0}",
    ).joinToString(";")
    guardarPrefLocal(CLAVE_PREFERENCIAS, s)
}

// ---------------------------------------------------------------------------------------------
// Almacén local para preferencias de interfaz (grupos plegados, tarjetas descartadas…)
// ---------------------------------------------------------------------------------------------

/** Lee una preferencia de interfaz guardada en el dispositivo (null si no hay o falla el almacén). */
fun leerPrefLocal(clave: String): String? = runCatching { almacenLocalPlataforma().leer(clave) }.getOrNull()

/** Guarda (o borra, con null) una preferencia de interfaz en el dispositivo. */
fun guardarPrefLocal(clave: String, valor: String?) {
    runCatching {
        val a = almacenLocalPlataforma()
        if (valor == null) a.quitar(clave) else a.escribir(clave, valor)
    }
}

/** Estado booleano recordado en el dispositivo: [valor] inicial si nunca se guardó. */
@Composable
fun rememberPrefBooleana(clave: String, valor: Boolean = false): androidx.compose.runtime.MutableState<Boolean> {
    val estado = remember(clave) { mutableStateOf(leerPrefLocal(clave)?.let { it == "1" } ?: valor) }
    return remember(clave) {
        object : androidx.compose.runtime.MutableState<Boolean> {
            override var value: Boolean
                get() = estado.value
                set(v) { estado.value = v; guardarPrefLocal(clave, if (v) "1" else "0") }
            override fun component1() = value
            override fun component2(): (Boolean) -> Unit = { value = it }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Medidas que dependen de las preferencias
// ---------------------------------------------------------------------------------------------

/** Alto mínimo de un campo de texto: 44 dp (48 con objetivos grandes). */
@Composable
fun altoCampo(): Dp = if (LocalPreferenciasAccesibilidad.current.objetivosGrandes) 48.dp else 44.dp

/** Espacio vertical de una fila: [base] cómodo; −25 % si el espaciado es compacto (solo escritorio). */
@Composable
fun espacioFila(base: Dp = 12.dp): Dp {
    val compacto = LocalPreferenciasAccesibilidad.current.espaciado == Espaciado.COMPACTO && !pe.expedita.ui.esCompacto()
    return if (compacto) base * 0.75f else base
}

// ---------------------------------------------------------------------------------------------
// Foco visible
// ---------------------------------------------------------------------------------------------

/** Último modo de entrada: el anillo de foco se muestra al navegar con el teclado, no al hacer clic. */
object ModoEntrada {
    var porTeclado by mutableStateOf(false)
}

/**
 * Anillo de foco de 2 dp en Sello alrededor de lo enfocable con el teclado (Tab). Ponlo antes de `clickable` /
 * `selectable` o en el modificador de un botón. [color] permite otro tono sobre fondos oscuros (barra lateral).
 */
fun Modifier.anilloFoco(forma: Shape? = null, color: Color? = null): Modifier = composed {
    var enfocado by remember { mutableStateOf(false) }
    val f = forma ?: MaterialTheme.shapes.small
    val c = color ?: ExpeditaTema.colores.sello
    this
        .onFocusChanged { enfocado = it.hasFocus }
        .then(if (enfocado && ModoEntrada.porTeclado) Modifier.border(2.dp, c, f) else Modifier)
}
