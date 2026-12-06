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
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.componentes.Pose

/** Un destino de primer nivel del menú (para «Ir a»). */
class DestinoBusqueda(val texto: String, val ruta: Any, val grupo: String = "Ir a", val sub: String? = null)

private class ItemBusqueda(val grupo: String, val texto: String, val sub: String?, val busqueda: String, val alElegir: () -> Unit)

private const val MAX_EXPEDIENTES = 30

/** Búsqueda global (BuscadorGlobal.tsx): acciones rápidas, secciones y expedientes. */
@Composable
fun Buscador(alCerrar: () -> Unit, destinos: List<DestinoBusqueda>, alIr: (Any) -> Unit, alAbrir: (String) -> Unit) {
    val d by LocalEstudio.current.datos.collectAsState()
    val programarAudiencia = LocalProgramarAudiencia.current
    var q by remember { mutableStateOf("") }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }

    fun y(bloque: () -> Unit): () -> Unit = { alCerrar(); bloque() }

    val todos = remember(d.expedientes, destinos) {
        buildList {
            add(ItemBusqueda("Crear", "Registrar acción", null, "crear nuevo registrar acción", y { alIr(RutaRegistrar()) }))
            add(ItemBusqueda("Crear", "Nueva notificación", null, "crear nuevo notificación", y { alIr(RutaBandeja(nueva = true)) }))
            add(ItemBusqueda("Crear", "Programar audiencia", null, "crear nuevo programar audiencia", y { programarAudiencia(null) }))
            for (x in destinos) add(ItemBusqueda(x.grupo, x.texto, x.sub, "${if (x.grupo == "Ir a") "ir" else x.grupo.lowercase()} ${x.texto} ${x.sub ?: ""}", y { alIr(x.ruta) }))
            for (e in d.expedientes) {
                add(
                    ItemBusqueda(
                        "Expedientes",
                        "${e.codigo?.let { "$it · " } ?: ""}${e.numero}",
                        e.cliente ?: e.demandante ?: "—",
                        listOf(e.codigo, e.numero, e.cliente, e.demandante, e.demandado, e.organo).filterNotNull().joinToString(" "),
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
        coincide.filter { it.grupo != "Expedientes" } + exps
    }

    val compacto = esCompacto()
    val teclaEsc = Modifier.onPreviewKeyEvent { ev ->
        // Esc cierra la búsqueda aunque el foco esté en el campo de texto
        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) { alCerrar(); true } else false
    }
    val campo: @Composable (Modifier) -> Unit = { m ->
        CampoTexto(q, { q = it }, "Buscar", m.focusRequester(foco), placeholder = "Código, número, cliente o sección…")
    }
    val vacio: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Michi(Pose.PENSANDO, Modifier.size(80.dp))
            Text("No hay coincidencias.", color = ExpeditaTema.colores.grafito)
        }
    }
    val lista: @Composable (Modifier) -> Unit = { m ->
        LazyColumn(m) {
            var ultimo = ""
            for (r in resultado) {
                val nuevoGrupo = r.grupo != ultimo
                ultimo = r.grupo
                item {
                    Column {
                        if (nuevoGrupo) {
                            Text(
                                r.grupo,
                                Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ExpeditaTema.colores.grafito,
                            )
                        }
                        Column(
                            Modifier.fillMaxWidth().then(if (compacto) Modifier.heightIn(min = 56.dp) else Modifier)
                                .clickable { r.alElegir() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(r.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (r.sub != null) Text(r.sub, style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (compacto) {
            // Celular: pantalla completa, campo + «Cerrar» arriba y resultados debajo.
            Column(Modifier.fillMaxSize().background(ExpeditaTema.colores.papel).then(teclaEsc)) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    campo(Modifier.weight(1f))
                    BotonTexto("Cerrar", alCerrar)
                }
                if (resultado.isEmpty()) vacio() else lista(Modifier.fillMaxWidth().weight(1f))
            }
            return@Dialog
        }
        Surface(
            Modifier.padding(12.dp).widthIn(max = 640.dp).fillMaxWidth().then(teclaEsc),
            shape = MaterialTheme.shapes.large,
            color = ExpeditaTema.colores.hoja,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                campo(Modifier.fillMaxWidth())
                if (resultado.isEmpty()) vacio() else lista(Modifier.heightIn(max = 420.dp))
                HorizontalDivider(color = ExpeditaTema.colores.linea)
                Text("Ctrl/⌘ + K para abrir o cerrar la búsqueda.", style = MaterialTheme.typography.labelSmall, color = ExpeditaTema.colores.grafito)
            }
        }
    }
}
