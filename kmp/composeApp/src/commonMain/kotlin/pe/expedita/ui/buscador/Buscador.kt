package pe.expedita.ui.buscador

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import pe.expedita.ui.esCompacto
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import pe.expedita.ui.componentes.CampoTexto
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.AparecerDialogo
import pe.expedita.ui.tema.tweenCorto
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalProgramarAudiencia
import pe.expedita.ui.RutaBandeja
import pe.expedita.ui.RutaRegistrar
import pe.expedita.ui.RutaAjustes
import pe.expedita.ui.RutaCalculadora
import pe.expedita.ui.RutaExpedientes
import pe.expedita.ui.LocalAlternarTema
import pe.expedita.ui.LocalVerAtajos
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

/** Un destino de primer nivel del menú (para «Ir a»). [atajo] se muestra a la derecha («G H»). */
class DestinoBusqueda(val texto: String, val ruta: Any, val grupo: String = "Ir a", val sub: String? = null, val atajo: String? = null)

private class ItemBusqueda(val grupo: String, val texto: String, val sub: String?, val busqueda: String, val atajo: String? = null, val alElegir: () -> Unit)

private const val MAX_EXPEDIENTES = 30

/** Orden de los grupos en la paleta. */
private val ORDEN_GRUPOS = listOf("Acciones", "Ir a", "Expedientes", "Ayuda")

/**
 * Paleta de comandos (Ctrl K o «/»): ejecuta acciones, va a secciones, busca expedientes y temas de ayuda.
 * ↑ ↓ para moverse, Enter para elegir, Esc para cerrar. Cada comando muestra su atajo a la derecha.
 */
@Composable
fun Buscador(alCerrar: () -> Unit, destinos: List<DestinoBusqueda>, alIr: (Any) -> Unit, alAbrir: (String) -> Unit) {
    val d by LocalEstudio.current.datos.collectAsState()
    val programarAudiencia = LocalProgramarAudiencia.current
    val alternarTema = LocalAlternarTema.current
    val verAtajos = LocalVerAtajos.current
    var q by remember { mutableStateOf("") }
    var seleccion by remember { mutableStateOf(0) }
    val foco = remember { FocusRequester() }
    val estadoLista = rememberLazyListState()
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }

    fun y(bloque: () -> Unit): () -> Unit = { alCerrar(); bloque() }

    val todos = remember(d.expedientes, destinos) {
        buildList {
            add(ItemBusqueda("Acciones", "Registrar acción", "Anota lo que hiciste en un expediente", "crear nuevo registrar acción", "R", y { alIr(RutaRegistrar()) }))
            add(ItemBusqueda("Acciones", "Nuevo expediente", null, "crear nuevo expediente", "E", y { alIr(RutaExpedientes(nuevo = true)) }))
            add(ItemBusqueda("Acciones", "Calcular plazo", "Calculadora de plazos procesales", "calcular plazo calculadora vencimiento", "G L", y { alIr(RutaCalculadora) }))
            add(ItemBusqueda("Acciones", "Programar audiencia", null, "crear nuevo programar audiencia", "A", y { programarAudiencia(null) }))
            add(ItemBusqueda("Acciones", "Nueva notificación", null, "crear nuevo notificación", "N", y { alIr(RutaBandeja(nueva = true)) }))
            add(ItemBusqueda("Acciones", "Cambiar tema", "Claro u oscuro", "cambiar tema claro oscuro modo", "T", y { alternarTema() }))
            add(ItemBusqueda("Acciones", "Accesibilidad", "Texto, contraste y movimiento", "accesibilidad texto contraste movimiento", "Ctrl ,", y { alIr(RutaAjustes("accesibilidad")) }))
            add(ItemBusqueda("Acciones", "Atajos de teclado", null, "atajos teclado ayuda", "?", y { verAtajos() }))
            for (x in destinos) {
                if (x.grupo == "Ir a" && x.texto == "Registrar acción") continue
                add(ItemBusqueda(x.grupo, x.texto, x.sub, "${if (x.grupo == "Ir a") "ir" else x.grupo.lowercase()} ${x.texto} ${x.sub ?: ""}", x.atajo, y { alIr(x.ruta) }))
            }
            for (e in d.expedientes) {
                add(
                    ItemBusqueda(
                        "Expedientes",
                        "${e.codigo?.let { "$it · " } ?: ""}${e.numero}",
                        e.cliente ?: e.demandante ?: "—",
                        listOf(e.codigo, e.numero, e.cliente, e.demandante, e.demandado, e.organo).filterNotNull().joinToString(" "),
                        null,
                        y { alAbrir(e.id) },
                    ),
                )
            }
        }
    }
    val t = q.trim().lowercase()
    val resultado = remember(todos, t) {
        // Sin texto no se listan los temas de ayuda (son muchos): solo aparecen al buscar
        val coincide = if (t.isEmpty()) todos.filter { it.grupo != "Ayuda" } else todos.filter { it.busqueda.lowercase().contains(t) }
        // Sin texto, solo unos pocos expedientes
        val exps = coincide.filter { it.grupo == "Expedientes" }.take(if (t.isEmpty()) 8 else MAX_EXPEDIENTES)
        val resto = coincide.filter { it.grupo != "Expedientes" } + exps
        resto.distinctBy { "${it.grupo}|${it.texto}|${it.sub}" }
            .sortedBy { ORDEN_GRUPOS.indexOf(it.grupo).let { i -> if (i < 0) ORDEN_GRUPOS.size else i } }
    }
    LaunchedEffect(t) { seleccion = 0 }
    val actual = seleccion.coerceIn(0, (resultado.size - 1).coerceAtLeast(0))
    LaunchedEffect(actual, resultado) { if (resultado.isNotEmpty()) runCatching { estadoLista.animateScrollToItem((actual - 2).coerceAtLeast(0)) } }

    val compacto = esCompacto()
    val teclas = Modifier.onPreviewKeyEvent { ev ->
        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (ev.key) {
            // Esc cierra aunque el foco esté en el campo de texto
            Key.Escape -> { alCerrar(); true }
            Key.DirectionDown -> { if (resultado.isNotEmpty()) seleccion = (actual + 1) % resultado.size; true }
            Key.DirectionUp -> { if (resultado.isNotEmpty()) seleccion = (actual - 1 + resultado.size) % resultado.size; true }
            Key.Enter, Key.NumPadEnter -> { resultado.getOrNull(actual)?.alElegir?.invoke(); resultado.isNotEmpty() }
            else -> false
        }
    }
    val campo: @Composable (Modifier) -> Unit = { m ->
        CampoTexto(q, { q = it }, "Buscar", m.focusRequester(foco), placeholder = "Escribe una acción, sección, expediente o tema…")
    }
    val vacio: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Icon(pe.expedita.ui.tema.Iconos.Buscar, contentDescription = null, Modifier.size(32.dp), tint = ExpeditaTema.colores.grafito)
            Text("No hay coincidencias.", color = ExpeditaTema.colores.grafito)
        }
    }
    val lista: @Composable (Modifier) -> Unit = { m ->
        LazyColumn(m, state = estadoLista) {
            var ultimo = ""
            resultado.forEachIndexed { indice, r ->
                val nuevoGrupo = r.grupo != ultimo
                ultimo = r.grupo
                item(key = "${r.grupo}|${r.texto}|${r.sub}") {
                    Column(Modifier.animateItem(fadeInSpec = tweenCorto(), placementSpec = null, fadeOutSpec = tweenCorto())) {
                        if (nuevoGrupo) {
                            Text(
                                r.grupo,
                                Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ExpeditaTema.colores.grafito,
                            )
                        }
                        val activo = indice == actual
                        Row(
                            Modifier.fillMaxWidth().then(if (compacto) Modifier.heightIn(min = 56.dp) else Modifier)
                                .clip(MaterialTheme.shapes.small)
                                .background(if (activo) ExpeditaTema.colores.linea.copy(alpha = 0.6f) else Color.Transparent)
                                .clickable { r.alElegir() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                Text(r.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (r.sub != null) Text(r.sub, style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (r.atajo != null && !compacto) {
                                Text(
                                    r.atajo,
                                    Modifier.border(1.dp, ExpeditaTema.colores.linea, RoundedCornerShape(5.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = ExpeditaTema.mono.copy(fontSize = 12.sp),
                                    color = ExpeditaTema.colores.grafito,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AparecerDialogo(if (compacto) Modifier.fillMaxSize() else Modifier) {
        if (compacto) {
            // Celular: pantalla completa, campo + «Cerrar» arriba y resultados debajo.
            Column(Modifier.fillMaxSize().background(ExpeditaTema.colores.papel).then(teclas)) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    campo(Modifier.weight(1f))
                    BotonTexto("Cerrar", alCerrar)
                }
                if (resultado.isEmpty()) vacio() else lista(Modifier.fillMaxWidth().weight(1f))
            }
        } else {
        Surface(
            Modifier.padding(12.dp).widthIn(max = 640.dp).fillMaxWidth().then(teclas),
            shape = MaterialTheme.shapes.large,
            color = ExpeditaTema.colores.hoja,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                campo(Modifier.fillMaxWidth())
                if (resultado.isEmpty()) vacio() else lista(Modifier.heightIn(max = 420.dp))
                HorizontalDivider(color = ExpeditaTema.colores.linea)
                Text("↑ ↓ para moverte · Enter para elegir · Esc para cerrar · Ctrl/⌘ + K abre y cierra.", style = MaterialTheme.typography.labelSmall, color = ExpeditaTema.colores.grafito)
            }
        }
        }
        }
    }
}
