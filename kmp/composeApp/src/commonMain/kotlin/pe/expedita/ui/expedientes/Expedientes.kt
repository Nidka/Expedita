package pe.expedita.ui.expedientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.expedita.application.casosuso.AgregarExpedienteCmd
import pe.expedita.application.casosuso.agregarExpediente
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.agenda.EstadoMovimiento
import pe.expedita.domain.agenda.NivelAbandono
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.agenda.estadoMovimiento
import pe.expedita.domain.shared.compararEs
import pe.expedita.ui.Datos
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.componentes.Codigo
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Fila
import pe.expedita.ui.componentes.Insignia
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.partes
import pe.expedita.ui.plural
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.Iconos

const val SIN_MATERIA = "Sin materia"
private const val TANDA = 100

/** Carpeta = materia tal cual el cuadro; solo se unifican mayúsculas y espacios. */
fun carpetaDe(e: Expediente): String {
    val m = (e.materia ?: "").replace(Regex("\\s+"), " ").trim()
    return if (m.isNotEmpty()) m.take(1).uppercase() + m.drop(1).lowercase() else SIN_MATERIA
}

private fun coincide(e: Expediente, q: String): Boolean =
    listOf(e.codigo, e.numero, e.cliente, e.demandante, e.demandado, e.organo, e.especialista, e.distrito, e.materia)
        .joinToString(" ") { it ?: "" }.lowercase().contains(q)

enum class Orden(val texto: String) {
    CODIGO("Ordenar por código"),
    CLIENTE("Ordenar por cliente"),
    QUIETOS("Más tiempo sin impulso"),
    RECIENTES("Movidos recientemente"),
}

enum class FiltroEstado(val texto: String) { ACTIVOS("Activos"), ARCHIVADOS("Archivados"), TODOS("Todos") }

data class Filtros(
    val busqueda: String = "",
    val estado: FiltroEstado = FiltroEstado.ACTIVOS,
    val distrito: String = "",
    val carpeta: String = "",
    val orden: Orden = Orden.CODIGO,
    val mostrar: Int = TANDA,
)

class FilaExp(val e: Expediente, val mov: EstadoMovimiento?)

/** Estado de la pantalla de expedientes (filtros). Vive mientras dura la app, para no perder la búsqueda al volver. */
class ExpedientesEstado {
    private val _filtros = MutableStateFlow(Filtros())
    val filtros: StateFlow<Filtros> = _filtros

    fun cambiar(f: (Filtros) -> Filtros) = _filtros.update { f(it).copy(mostrar = TANDA) }
    fun mostrarMas() = _filtros.update { it.copy(mostrar = it.mostrar + TANDA) }

    companion object {
        fun lista(d: Datos, f: Filtros): Pair<List<Expediente>, List<FilaExp>> {
            val base = d.expedientes.filter {
                (f.estado == FiltroEstado.TODOS || (f.estado == FiltroEstado.ACTIVOS) == (it.estado == EstadoExpediente.ACTIVO)) &&
                    (f.distrito.isEmpty() || it.distrito == f.distrito)
            }
            val q = f.busqueda.trim().lowercase()
            val porCodigo = Comparator<FilaExp> { a, b -> compararEs(a.e.codigo ?: "~", b.e.codigo ?: "~", numerico = true) }
            val comparador = when (f.orden) {
                Orden.CODIGO -> porCodigo
                Orden.CLIENTE -> Comparator<FilaExp> { a, b -> compararEs(partes(a.e), partes(b.e)) }.then(porCodigo)
                Orden.QUIETOS -> compareByDescending<FilaExp> { it.mov?.dias ?: -1 }.then(porCodigo)
                Orden.RECIENTES -> compareBy<FilaExp> { it.mov?.dias ?: 1_000_000_000 }.then(porCodigo)
            }
            val filas = base
                .filter { if (q.isNotEmpty()) coincide(it, q) else f.carpeta.isEmpty() || carpetaDe(it) == f.carpeta }
                .map { FilaExp(it, estadoMovimiento(it, d.ultimaAccion, d.contexto)) }
                .sortedWith(comparador)
            return base to filas
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaExpedientes(alAbrir: (String) -> Unit, abrirNuevo: Boolean = false) {
    val d by LocalEstudio.current.datos.collectAsState()
    val estado = remember { ExpedientesEstado() }
    val f by estado.filtros.collectAsState()
    var agregando by remember { mutableStateOf(abrirNuevo) }

    val (base, lista) = remember(d, f.busqueda, f.estado, f.distrito, f.carpeta, f.orden) { ExpedientesEstado.lista(d, f) }
    val distritos = remember(d.expedientes) { d.expedientes.mapNotNull { it.distrito?.ifEmpty { null } }.distinct().sorted() }
    val carpetas = remember(base) {
        base.groupingBy { carpetaDe(it) }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
    }
    val busqueda = f.busqueda.trim()
    val visibles = lista.take(f.mostrar)

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Pagina {
                Column {
                    EncabezadoPagina(
                        "Expedientes",
                        "${plural(d.expedientes.count { it.estado == EstadoExpediente.ACTIVO }, "activo", "activos")} · ${plural(carpetas.size, "carpeta", "carpetas")} por materia",
                        acciones = { Button({ agregando = true }) { Text("Agregar expediente") } },
                        ayuda = "expedientes",
                    )
                    OutlinedTextField(
                        value = f.busqueda,
                        onValueChange = { v -> estado.cambiar { it.copy(busqueda = v) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Iconos.Buscar, contentDescription = null) },
                        placeholder = { Text("Buscar en todas las carpetas") },
                        label = { Text("Buscar por código, número, cliente o juzgado") },
                        shape = MaterialTheme.shapes.small,
                    )
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Selector("Estado", f.estado, FiltroEstado.entries, { it.texto }, Modifier.width(220.dp)) { v -> estado.cambiar { it.copy(estado = v) } }
                        Selector("Distrito judicial", f.distrito, listOf("") + distritos, { it.ifEmpty { "Todos los distritos" } }, Modifier.width(220.dp)) { v -> estado.cambiar { it.copy(distrito = v) } }
                        Selector("Ordenar", f.orden, Orden.entries, { it.texto }, Modifier.width(220.dp)) { v -> estado.cambiar { it.copy(orden = v) } }
                    }
                    LazyRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Carpeta("Todas", base.size, busqueda.isEmpty() && f.carpeta.isEmpty()) { estado.cambiar { it.copy(carpeta = "", busqueda = "") } } }
                        items(carpetas.toList(), key = { it.key }) { (nombre, n) ->
                            Carpeta(nombre, n, busqueda.isEmpty() && f.carpeta == nombre) { estado.cambiar { it.copy(carpeta = nombre, busqueda = "") } }
                        }
                    }
                    Text(
                        if (busqueda.isNotEmpty()) "${plural(lista.size, "resultado", "resultados")} en todas las carpetas"
                        else "${f.carpeta.ifEmpty { "Todas las carpetas" }} · ${lista.size}",
                        Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (lista.isEmpty()) {
            item {
                Pagina {
                    EstadoVacio(
                        if (d.expedientes.isNotEmpty()) "No hay expedientes con estos filtros" else "Aún no hay expedientes",
                        if (d.expedientes.isNotEmpty()) Pose.PENSANDO else Pose.LIBROS,
                        texto = if (d.expedientes.isEmpty()) "Agrégalos uno a uno con su número o importa tu cuadro de Excel desde Ajustes." else null,
                        accion = if (d.expedientes.isEmpty()) ({ Button({ agregando = true }) { Text("Agregar el primero") } }) else null,
                    )
                }
            }
        } else {
            item {
                Pagina {
                    Lista {
                        for (fila in visibles) FilaExpediente(fila, d.config.diasSinMovimiento) { alAbrir(fila.e.id) }
                    }
                }
            }
            if (lista.size > f.mostrar) {
                item {
                    Pagina {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${f.mostrar} de ${lista.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton({ estado.mostrarMas() }) { Text("Mostrar ${minOf(TANDA, lista.size - f.mostrar)} más") }
                        }
                    }
                }
            }
        }
        item { Pagina { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 32.dp)) } }
    }
    if (agregando) DialogoAgregar(alCerrar = { agregando = false }, alAgregar = { agregando = false; alAbrir(it) })
}

@Composable
private fun Carpeta(texto: String, n: Int, activa: Boolean, alPulsar: () -> Unit) {
    FilterChip(
        selected = activa,
        onClick = alPulsar,
        label = { Text("$texto  $n", maxLines = 1) },
    )
}

@Composable
private fun FilaExpediente(fila: FilaExp, diasAlerta: Int, alPulsar: () -> Unit) {
    val e = fila.e
    val mov = fila.mov
    Fila(
        titulo = partes(e),
        detalle = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!e.codigo.isNullOrEmpty()) Codigo(e.codigo!!)
                Mono(e.numero, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val sub = listOfNotNull(e.organo?.ifEmpty { null }, if (e.estado == EstadoExpediente.ARCHIVADO) "Archivado" else e.etapa?.ifEmpty { null }).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        },
        fin = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when {
                    mov?.abandono != null -> Insignia(if (mov.abandono == NivelAbandono.RIESGO) Severidad.VENCIDO else Severidad.URGENTE, "Abandono")
                    mov != null -> Text(
                        if (mov.dias == 1) "1 día" else "${mov.dias} días",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mov.dias > diasAlerta) ExpeditaTema.colores.advertenciaTexto else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        alPulsar = alPulsar,
    )
}

/** Alta rápida: basta el número del expediente (use case agregarExpediente). */
@Composable
private fun DialogoAgregar(alCerrar: () -> Unit, alAgregar: (String) -> Unit) {
    val c = LocalEstudio.current.c
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var numero by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf("") }
    var cliente by remember { mutableStateOf("") }
    var materia by remember { mutableStateOf("") }
    var organo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!guardando) alCerrar() },
        title = { Text("Agregar expediente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Basta el número del Poder Judicial; la vía se deduce sola.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(numero, { numero = it; error = null }, label = { Text("Número de expediente") }, placeholder = { Text("00000-0000-0-0000-JR-CI-00") }, singleLine = true, isError = error != null, supportingText = error?.let { { Text(it) } })
                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código interno (opcional)") }, singleLine = true)
                OutlinedTextField(cliente, { cliente = it }, label = { Text("Cliente (opcional)") }, singleLine = true)
                OutlinedTextField(materia, { materia = it }, label = { Text("Materia (opcional)") }, singleLine = true)
                OutlinedTextField(organo, { organo = it }, label = { Text("Juzgado / órgano (opcional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = !guardando,
                onClick = {
                    guardando = true
                    scope.launch {
                        try {
                            val e = agregarExpediente(c, AgregarExpedienteCmd(numero, codigo, cliente, materia, organo))
                            avisar("Expediente agregado")
                            alAgregar(e.id)
                        } catch (ex: Exception) {
                            error = ex.message
                            guardando = false
                        }
                    }
                },
            ) { Text(if (guardando) "Guardando…" else "Agregar") }
        },
        dismissButton = { TextButton(alCerrar, enabled = !guardando) { Text("Cancelar") } },
    )
}
