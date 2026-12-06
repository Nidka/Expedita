package pe.expedita.ui.expedientes

import pe.expedita.ui.componentes.FilaCampos
import pe.expedita.ui.componentes.PanelFormulario
import pe.expedita.ui.esCompacto
import pe.expedita.ui.componentes.ChipFiltro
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.CampoTexto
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
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.shared.sumarDias
import pe.expedita.domain.Expediente
import pe.expedita.domain.expediente.formatearNumeroExpedienteConCursor
import pe.expedita.domain.expediente.validarNumeroExpediente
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import pe.expedita.ui.ClaseAncho
import pe.expedita.ui.LocalClaseAncho
import pe.expedita.ui.componentes.AccionPrincipal
import pe.expedita.ui.componentes.EstadoContenido
import pe.expedita.ui.componentes.PlantillaLista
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

/** «Vistas rápidas»: filtros locales de un toque sobre la lista. No hay responsable por expediente, así que no hay vista «Míos». */
enum class VistaRapida(val texto: String) { TODOS("Todos"), CON_PLAZO("Con plazo esta semana"), SIN_MOVIMIENTO("Sin movimiento 30+ días") }

private const val DIAS_SIN_MOVIMIENTO_VISTA = 30

data class Filtros(
    val busqueda: String = "",
    val estado: FiltroEstado = FiltroEstado.ACTIVOS,
    val distrito: String = "",
    val carpeta: String = "",
    val orden: Orden = Orden.CODIGO,
    val vista: VistaRapida = VistaRapida.TODOS,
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
            val conPlazo: Set<String> = if (f.vista != VistaRapida.CON_PLAZO) emptySet() else {
                val limite = sumarDias(d.hoy, 7)
                buildSet {
                    for (n in d.notificaciones) if (n.estado == EstadoNotificacion.PENDIENTE && n.expedienteId != null && n.vencimiento != null && n.vencimiento!! <= limite) add(n.expedienteId!!)
                    for (a in d.acciones) if (!a.proximaCumplida && a.proximaFecha != null && a.proximaFecha!! <= limite) add(a.expedienteId)
                }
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
                .filter { f.vista != VistaRapida.CON_PLAZO || it.e.id in conPlazo }
                .filter { f.vista != VistaRapida.SIN_MOVIMIENTO || (it.mov?.dias ?: 0) >= DIAS_SIN_MOVIMIENTO_VISTA }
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
    var seleccionado by remember { mutableStateOf<String?>(null) }
    val muyAmplio = LocalClaseAncho.current == ClaseAncho.MUY_AMPLIO

    val (base, lista) = remember(d, f.busqueda, f.estado, f.distrito, f.carpeta, f.orden, f.vista) { ExpedientesEstado.lista(d, f) }
    val distritos = remember(d.expedientes) { d.expedientes.mapNotNull { it.distrito?.ifEmpty { null } }.distinct().sorted() }
    val carpetas = remember(base) {
        base.groupingBy { carpetaDe(it) }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
    }
    val busqueda = f.busqueda.trim()
    val visibles = lista.take(f.mostrar)
    var masFiltros by remember { mutableStateOf(false) }
    // Filtros secundarios activos (distrito, orden distinto del predeterminado, estado distinto de «Activos»).
    val extras = listOf(f.distrito.isNotEmpty(), f.orden != Orden.CODIGO, f.estado != FiltroEstado.ACTIVOS).count { it }
    // Navegación con teclado: ↑/↓ mueven el resaltado y Enter abre. -1 = sin resaltado (se reinicia al cambiar la lista).
    var resaltado by remember { mutableIntStateOf(-1) }
    val estadoLista = rememberLazyListState()
    val agregar = { agregando = true }
    val contenidoEstado = when {
        d.cargando && d.expedientes.isEmpty() -> EstadoContenido.Cargando
        lista.isEmpty() -> EstadoContenido.Vacio(
            if (d.expedientes.isNotEmpty()) "No hay expedientes con estos filtros" else "Aún no hay expedientes",
            detalle = if (d.expedientes.isEmpty()) "Agrégalos uno a uno con su número o importa tu cuadro de Excel desde Ajustes." else "Prueba con otra búsqueda o quita algún filtro.",
            accion = if (d.expedientes.isEmpty()) AccionPrincipal("Agregar el primero", agregar) else null,
        )
        else -> EstadoContenido.Listo
    }

    LaunchedEffect(f.busqueda, f.estado, f.distrito, f.carpeta, f.orden, f.vista) { resaltado = -1 }
    LaunchedEffect(resaltado) {
        if (resaltado >= 0) {
            val visibleInfo = estadoLista.layoutInfo.visibleItemsInfo
            if (visibleInfo.isEmpty() || resaltado < visibleInfo.first().index || resaltado > visibleInfo.last().index) estadoLista.scrollToItem(resaltado)
        }
    }
    val teclas = Modifier.onPreviewKeyEvent { ev ->
        if (ev.type != KeyEventType.KeyDown || ev.isCtrlPressed || ev.isMetaPressed || ev.isAltPressed || visibles.isEmpty()) return@onPreviewKeyEvent false
        when (ev.key) {
            Key.DirectionDown, Key.DirectionUp -> {
                val nuevo = if (ev.key == Key.DirectionDown) minOf(resaltado + 1, visibles.lastIndex) else maxOf(resaltado - 1, 0)
                resaltado = nuevo
                if (muyAmplio) seleccionado = visibles[nuevo].e.id
                true
            }
            Key.Enter, Key.NumPadEnter -> if (resaltado in visibles.indices) { alAbrir(visibles[resaltado].e.id); true } else false
            else -> false
        }
    }
    PlantillaLista(
        modifier = teclas,
        estadoLista = estadoLista,
        titulo = "Expedientes",
        cantidad = lista.size,
        accionPrincipal = AccionPrincipal("Agregar expediente", agregar, Iconos.Registrar),
        herramientas = {
            HerramientasLista(
                busqueda = f.busqueda,
                alBuscar = { v -> estado.cambiar { it.copy(busqueda = v) } },
                placeholder = "Código, número, cliente o juzgado",
                contador = if (busqueda.isNotEmpty()) "${plural(lista.size, "resultado", "resultados")} en todas las carpetas"
                else "${f.carpeta.ifEmpty { "Todas las carpetas" }} · ${plural(d.expedientes.count { it.estado == EstadoExpediente.ACTIVO }, "activo", "activos")}",
                filtros = {
                    for (v in VistaRapida.entries) ChipFiltro(v.texto, f.vista == v, { estado.cambiar { it.copy(vista = v) } })
                    ChipFiltro(if (extras > 0) "Más filtros · $extras" else "Más filtros", extras > 0, { masFiltros = true })
                },
            )
            // Carpetas por materia: una segunda línea de chips que se desplaza.
            LazyRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Carpeta("Todas", base.size, busqueda.isEmpty() && f.carpeta.isEmpty()) { estado.cambiar { it.copy(carpeta = "", busqueda = "") } } }
                items(carpetas.toList(), key = { it.key }) { (nombre, n) ->
                    Carpeta(nombre, n, busqueda.isEmpty() && f.carpeta == nombre) { estado.cambiar { it.copy(carpeta = nombre, busqueda = "") } }
                }
            }
        },
        estado = contenidoEstado,
        contenido = {
            itemsIndexed(visibles, key = { _, it -> it.e.id }) { i, fila ->
                Column(Modifier.animateItem()) { FilaExpediente(
                    fila,
                    d.config.diasSinMovimiento,
                    seleccionada = muyAmplio && seleccionado == fila.e.id,
                    resaltada = i == resaltado,
                ) { if (muyAmplio) seleccionado = fila.e.id else alAbrir(fila.e.id) } }
            }
            if (lista.size > f.mostrar) {
                item(key = "mas") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${f.mostrar} de ${lista.size}", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
                        BotonContorno("Mostrar ${minOf(TANDA, lista.size - f.mostrar)} más", { estado.mostrarMas() })
                    }
                }
            }
        },
        detalle = {
            val sel = seleccionado?.let { id -> lista.firstOrNull { it.e.id == id } }
            if (sel == null) {
                EstadoVacio("Elige un expediente", icono = Iconos.Expedientes, detalle = "Verás su resumen aquí, sin salir de la lista.")
            } else {
                ResumenExpediente(sel, d.config.diasSinMovimiento) { alAbrir(sel.e.id) }
            }
        },
    )
    if (agregando) DialogoAgregar(alCerrar = { agregando = false }, alAgregar = { agregando = false; alAbrir(it) })
    if (masFiltros) PanelMasFiltros(f, distritos, alAplicar = { dis, ord, est -> estado.cambiar { it.copy(distrito = dis, orden = ord, estado = est) }; masFiltros = false }, alCerrar = { masFiltros = false })
}

/** Panel de detalle (desde MUY_AMPLIO): resumen de la ficha y el botón para abrirla completa. */
@Composable
private fun ResumenExpediente(fila: FilaExp, diasAlerta: Int, alAbrirFicha: () -> Unit) {
    val e = fila.e
    val mov = fila.mov
    val x = ExpeditaTema.colores
    val datos = listOf(
        "Estado" to if (e.estado == EstadoExpediente.ACTIVO) "Activo" else "Archivado",
        "Materia" to e.materia,
        "Juzgado" to e.organo,
        "Etapa" to e.etapa,
        "Distrito" to e.distrito,
        "Especialista" to e.especialista,
        "Último acto" to e.ultimoActo,
        "Actuación pendiente" to e.actuacionPendiente,
    ).filter { !it.second.isNullOrEmpty() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(e.codigo?.ifEmpty { null } ?: "Expediente", style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Mono(e.numero, color = x.grafito)
            Text(partes(e), style = MaterialTheme.typography.bodyMedium, color = x.textoCuerpo, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (mov != null) {
            val texto = (if (mov.dias == 1) "1 día" else "${mov.dias} días") + " sin impulso"
            if (mov.abandono != null) Insignia(if (mov.abandono == NivelAbandono.RIESGO) Severidad.VENCIDO else Severidad.URGENTE, "Abandono · $texto")
            else Text(texto, style = MaterialTheme.typography.labelLarge, color = if (mov.dias > diasAlerta) x.ambarTexto else x.grafito)
        }
        BotonPrimario("Abrir ficha", alAbrirFicha)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((k, v) in datos) {
                Column {
                    Text(k, style = MaterialTheme.typography.labelMedium, color = x.grafito)
                    Text(v!!, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun Carpeta(texto: String, n: Int, activa: Boolean, alPulsar: () -> Unit) {
    ChipFiltro("$texto  $n", activa, alPulsar)
}

@Composable
private fun FilaExpediente(fila: FilaExp, diasAlerta: Int, seleccionada: Boolean, resaltada: Boolean = false, modifier: Modifier = Modifier, alPulsar: () -> Unit) {
    val e = fila.e
    val mov = fila.mov
    Fila(
        titulo = partes(e),
        modifier = modifier
            .then(if (seleccionada) Modifier.background(MaterialTheme.colorScheme.surfaceVariant) else Modifier)
            .then(if (resaltada) Modifier.background(ExpeditaTema.colores.linea.copy(alpha = 0.45f)).semantics { selected = true } else Modifier),
        detalle = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!e.codigo.isNullOrEmpty()) Codigo(e.codigo!!)
                Mono(e.numero, color = ExpeditaTema.colores.grafito)
            }
            val sub = listOfNotNull(e.organo?.ifEmpty { null }, if (e.estado == EstadoExpediente.ARCHIVADO) "Archivado" else e.etapa?.ifEmpty { null }).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelSmall, color = ExpeditaTema.colores.grafito, maxLines = 1)
        },
        fin = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when {
                    mov?.abandono != null -> Insignia(if (mov.abandono == NivelAbandono.RIESGO) Severidad.VENCIDO else Severidad.URGENTE, "Abandono")
                    mov != null -> Text(
                        if (mov.dias == 1) "1 día" else "${mov.dias} días",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mov.dias > diasAlerta) ExpeditaTema.colores.advertenciaTexto else ExpeditaTema.colores.grafito,
                    )
                }
            }
        },
        alPulsar = alPulsar,
    )
}

/** Alta rápida: basta el número del expediente (use case agregarExpediente). Panel lateral de la plantilla «Formulario». */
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

    PanelFormulario(
        abierto = true,
        titulo = "Agregar expediente",
        alCerrar = { if (!guardando) alCerrar() },
        guardarTexto = if (guardando) "Guardando…" else "Agregar",
        guardarHabilitado = !guardando && numero.isNotBlank(),
        alGuardar = {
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
    ) {
        Text("Basta el número del Poder Judicial; la vía se deduce sola.", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.sello)
        CampoTexto(numero, { numero = it; error = null }, "Número de expediente", Modifier.fillMaxWidth(), placeholder = "00000-0000-0-0000-JR-CI-00", error = error, mono = true,
            validar = ::validarNumeroExpediente, formato = { t, c -> formatearNumeroExpedienteConCursor(t, c).let { it.texto to it.cursor } })
        FilaCampos {
            CampoTexto(codigo, { codigo = it }, "Código interno", Modifier.fillMaxWidth(), placeholder = "Opcional")
            CampoTexto(cliente, { cliente = it }, "Cliente", Modifier.fillMaxWidth(), placeholder = "Opcional")
        }
        MasOpciones(inicialAbierto = materia.isNotEmpty() || organo.isNotEmpty()) {
            CampoTexto(materia, { materia = it }, "Materia (opcional)", Modifier.fillMaxWidth())
            CampoTexto(organo, { organo = it }, "Juzgado / órgano (opcional)", Modifier.fillMaxWidth())
        }
    }
}

/** «Más filtros»: lo secundario (estado, distrito judicial, orden) en un panel, para dejar la lista con una sola fila de chips. */
@Composable
private fun PanelMasFiltros(f: Filtros, distritos: List<String>, alAplicar: (String, Orden, FiltroEstado) -> Unit, alCerrar: () -> Unit) {
    var distrito by remember { mutableStateOf(f.distrito) }
    var orden by remember { mutableStateOf(f.orden) }
    var est by remember { mutableStateOf(f.estado) }
    PanelFormulario(
        abierto = true,
        titulo = "Más filtros",
        alCerrar = alCerrar,
        guardarTexto = "Aplicar",
        alGuardar = { alAplicar(distrito, orden, est) },
    ) {
        Selector("Estado", est, FiltroEstado.entries, { it.texto }, Modifier.fillMaxWidth()) { est = it }
        Selector("Distrito judicial", distrito, listOf("") + distritos, { it.ifEmpty { "Todos los distritos" } }, Modifier.fillMaxWidth()) { distrito = it }
        Selector("Ordenar", orden, Orden.entries, { it.texto }, Modifier.fillMaxWidth()) { orden = it }
        BotonTexto("Quitar filtros", { distrito = ""; orden = Orden.CODIGO; est = FiltroEstado.ACTIVOS })
    }
}
