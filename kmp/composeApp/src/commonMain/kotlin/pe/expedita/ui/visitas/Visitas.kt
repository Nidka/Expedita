package pe.expedita.ui.visitas

import pe.expedita.ui.componentes.ChipFiltro
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.casosuso.BorradorItemVisita
import pe.expedita.application.casosuso.ProgramarVisitasCmd
import pe.expedita.application.casosuso.guardarResultadosVisita
import pe.expedita.application.casosuso.programarVisitas
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.EstadoVisita
import pe.expedita.domain.Visita
import pe.expedita.domain.visitas.DISTRITOS_LIMA
import pe.expedita.domain.visitas.GrupoVisita
import pe.expedita.domain.visitas.ItemRuta
import pe.expedita.domain.visitas.VisitaRuta
import pe.expedita.domain.visitas.agruparPorJuzgado
import pe.expedita.domain.visitas.esSoloImpulso
import pe.expedita.domain.visitas.hojaDeRuta
import pe.expedita.domain.visitas.motivoVisita
import pe.expedita.ui.Datos
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.CampoFecha
import pe.expedita.ui.componentes.Codigo
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.Mono
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import pe.expedita.domain.Expediente
import pe.expedita.ui.componentes.AccionPrincipal
import pe.expedita.ui.componentes.EstadoContenido
import pe.expedita.ui.componentes.FilaCampos
import pe.expedita.ui.componentes.PanelFormulario
import pe.expedita.ui.componentes.PlantillaLista
import pe.expedita.ui.expedientes.HerramientasLista
import pe.expedita.ui.tema.Iconos
import pe.expedita.ui.tema.IconosCasos
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.plural
import pe.expedita.ui.tema.ExpeditaTema

/** Visitas a juzgados (Visitas.tsx): planificar la ruta por juzgado y registrar lo hallado. */
@Composable
fun PantallaVisitas(alAbrir: (String) -> Unit) {
    var pestana by remember { mutableStateOf(0) }
    AnimatedContent(pestana, transitionSpec = { fadeIn(tweenCorto()) togetherWith fadeOut(tweenCorto()) }, label = "visitas") { p ->
        if (p == 0) Planificar(alAbrir) { pestana = it } else Programadas(alAbrir) { pestana = it }
    }
}

/** «Planificar» y «Programadas» como chips bajo el título. */
@Composable
private fun PestanasVisitas(actual: Int, alCambiar: (Int) -> Unit) {
    ChipFiltro("Planificar", actual == 0, { alCambiar(0) })
    ChipFiltro("Programadas", actual == 1, { alCambiar(1) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Planificar(alAbrir: (String) -> Unit, alCambiarPestana: (Int) -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    val presentes = remember(d.expedientes) { d.expedientes.mapNotNull { it.distrito?.ifEmpty { null } }.distinct() }
    var distritos by remember { mutableStateOf(DISTRITOS_LIMA.filter { it in presentes }.toSet()) }
    var soloPendientes by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf(setOf<String>()) }
    var programando by remember { mutableStateOf(false) }
    var fechaVisita by remember { mutableStateOf<LocalDate?>(d.calendario.sumarHabiles(d.hoy, 1)) }
    var responsable by remember { mutableStateOf(d.sesion.miembro.nombre) }
    var guardando by remember { mutableStateOf(false) }

    val ultimaVisita = remember(d.acciones) {
        val m = HashMap<String, LocalDate>()
        for (a in d.acciones) if (a.tipo.texto.startsWith("Visita")) {
            val p = m[a.expedienteId]
            if (p == null || a.fecha > p) m[a.expedienteId] = a.fecha
        }
        m
    }
    val sedes = remember(d.tablas.juzgados) { d.tablas.juzgados.associate { it.clave to (it.sede ?: "") } }
    val enVisita = remember(d.visitas) {
        d.visitas.filter { it.estado == EstadoVisita.PROGRAMADA }.flatMap { v -> v.items.map { it.expedienteId } }.toSet()
    }
    val busqueda = q.trim().lowercase()
    val grupos = remember(d.expedientes, distritos, soloPendientes, busqueda) {
        agruparPorJuzgado(
            d.expedientes.filter {
                it.estado == EstadoExpediente.ACTIVO &&
                    (it.distrito ?: "") in distritos &&
                    (!soloPendientes || !esSoloImpulso(it.actuacionPendiente) || it.faltaRealizar == true) &&
                    (busqueda.isEmpty() || listOf(it.codigo, it.numero, it.cliente, it.demandante, it.demandado, it.organo, it.especialista).joinToString(" ") { s -> s ?: "" }.lowercase().contains(busqueda))
            },
        )
    }
    val total = grupos.sumOf { it.expedientes.size }

    fun alternar(ids: List<String>, marcar: Boolean) {
        sel = if (marcar) sel + ids else sel - ids.toSet()
    }

    fun programar() {
        val f = fechaVisita ?: return avisar("Elige la fecha de la visita.")
        guardando = true
        scope.launch {
            try {
                val v = programarVisitas(
                    c,
                    ProgramarVisitasCmd(d.expedientes.filter { it.id in sel }, f, responsable, sedes.filterValues { it.isNotBlank() }),
                )
                avisar("${plural(v.size, "visita programada", "visitas programadas")} para el ${fecha(f)}")
                sel = emptySet()
                programando = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo programar.")
            } finally {
                guardando = false
            }
        }
    }

    val ordenados = DISTRITOS_LIMA.filter { it in presentes } + presentes.filter { it !in DISTRITOS_LIMA }.sorted()
    PlantillaLista(
        titulo = "Visitas a juzgados",
        cantidad = grupos.size,
        accionPrincipal = if (sel.isNotEmpty()) AccionPrincipal("Programar visita (${sel.size})", { programando = true }, Iconos.Registrar) else null,
        herramientas = {
            HerramientasLista(
                busqueda = q,
                alBuscar = { q = it },
                placeholder = "Código, cliente o juzgado",
                contador = "${plural(grupos.size, "juzgado", "juzgados")} · ${plural(total, "expediente activo", "expedientes activos")}" +
                    if (sel.isNotEmpty()) " · ${sel.size} marcados" else " · Marca expedientes para programar la ruta.",
                filtros = {
                    PestanasVisitas(0, alCambiarPestana)
                    for (dist in ordenados) {
                        val on = dist in distritos
                        ChipFiltro(dist, on, { distritos = if (on) distritos - dist else distritos + dist })
                    }
                    ChipFiltro("Con actuación pendiente", soloPendientes, { soloPendientes = !soloPendientes })
                },
            )
        },
        estado = when {
            d.cargando && d.expedientes.isEmpty() -> EstadoContenido.Cargando
            grupos.isEmpty() -> EstadoContenido.Vacio("No hay expedientes activos con estos filtros", detalle = "Prueba con otro distrito o quita la búsqueda.", icono = IconosCasos.Mapa)
            else -> EstadoContenido.Listo
        },
        contenido = {
            for (g in grupos) {
                val ids = g.expedientes.map { it.id }
                item(key = "g${g.clave}") {
                    EncabezadoJuzgado(g, ids.all { it in sel }, sedes[g.clave] ?: "", Modifier.animateItem()) { alternar(ids, it) }
                }
                items(g.expedientes, key = { "e${g.clave}${it.id}" }) { e ->
                    Column(Modifier.animateItem()) { FilaVisita(e, e.id in sel, ultimaVisita[e.id], e.id in enVisita, { alternar(listOf(e.id), it) }, alAbrir) }
                }
            }
        },
    )

    PanelFormulario(
        abierto = programando,
        titulo = "Programar visita",
        alCerrar = { programando = false },
        guardarTexto = if (guardando) "Programando…" else "Programar visita",
        guardarHabilitado = !guardando && fechaVisita != null && sel.isNotEmpty(),
        alGuardar = ::programar,
    ) {
        Text(
            "${plural(sel.size, "expediente marcado", "expedientes marcados")}. Se crea una visita por juzgado.",
            style = MaterialTheme.typography.bodySmall,
            color = ExpeditaTema.colores.sello,
        )
        FilaCampos {
            CampoFecha(fechaVisita, { fechaVisita = it }, "Fecha de visita", Modifier.fillMaxWidth(), minimo = d.hoy)
            pe.expedita.ui.fase2b.CampoTexto(responsable, { responsable = it }, "¿Quién va?", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun EncabezadoJuzgado(g: GrupoVisita, todos: Boolean, sede: String, modifier: Modifier = Modifier, alternar: (Boolean) -> Unit) {
    Row(modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.Top) {
        Checkbox(todos, { alternar(it) })
        Column(Modifier.weight(1f).padding(top = 12.dp)) {
            Text(g.nombre, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Text("${g.distrito} · ${plural(g.expedientes.size, "expediente", "expedientes")}", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
        }
        SedeJuzgado(g.clave, g.nombre, sede)
    }
    Separador()
}

@Composable
private fun FilaVisita(e: Expediente, marcado: Boolean, ultima: LocalDate?, enVisita: Boolean, alternar: (Boolean) -> Unit, alAbrir: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { alternar(!marcado) }.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Checkbox(marcado, { alternar(it) })
        Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!e.codigo.isNullOrEmpty()) Codigo(e.codigo!!)
                Box(Modifier.clickable { alAbrir(e.id) }) { Mono(e.numero, color = ExpeditaTema.colores.sello) }
            }
            Text(
                (e.cliente ?: e.demandante ?: "—") + (e.especialista?.let { " · Esp. $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = ExpeditaTema.colores.grafito,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(motivoVisita(e), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "Última visita: ${ultima?.let { fecha(it) } ?: "nunca"}" + if (enVisita) " · ya está en una visita programada" else "",
                style = MaterialTheme.typography.labelMedium,
                color = ExpeditaTema.colores.grafito,
            )
        }
    }
    Separador()
}

/** Sede del juzgado: texto discreto que se edita en línea. */
@Composable
private fun SedeJuzgado(clave: String, nombre: String, sede: String) {
    val c = LocalEstudio.current.c
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var editando by remember { mutableStateOf(false) }
    var valor by remember(sede) { mutableStateOf(sede) }
    fun guardar() {
        editando = false
        if (valor.trim() == sede) return
        scope.launch {
            try {
                c.juzgados.guardarSede(clave, nombre, valor)
                avisar("Sede guardada")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar la sede.")
            }
        }
    }
    if (editando) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            pe.expedita.ui.fase2b.CampoTexto(valor, { valor = it }, "Sede de $nombre", Modifier.widthIn(min = 180.dp, max = 280.dp), marcador = "Sede, dirección o piso")
            BotonTexto("Guardar", ::guardar)
        }
    } else {
        BotonTexto(sede.ifEmpty { "Agregar sede" }, { editando = true })
    }
}

@Composable
private fun Programadas(alAbrir: (String) -> Unit, alCambiarPestana: (Int) -> Unit) {
    val d by LocalEstudio.current.datos.collectAsState()
    val portapapeles = LocalClipboardManager.current
    val avisar = LocalAvisar.current
    val porFecha = remember(d.visitas) { d.visitas.sortedByDescending { it.fecha }.groupBy { it.fecha }.entries.toList() }

    fun copiar(f: LocalDate, visitas: List<Visita>) {
        val texto = hojaDeRuta(
            fecha(f),
            visitas.map { v ->
                VisitaRuta(
                    v.juzgado, v.sede, v.responsable,
                    v.items.map { i ->
                        val e = d.expPorId[i.expedienteId]
                        ItemRuta(e?.codigo, e?.numero ?: "", i.motivo)
                    },
                )
            },
        )
        portapapeles.setText(AnnotatedString(texto))
        avisar("Hoja de ruta copiada. Pégala en WhatsApp.")
    }

    PlantillaLista(
        titulo = "Visitas a juzgados",
        cantidad = porFecha.sumOf { it.value.size },
        accionPrincipal = null,
        herramientas = { HerramientasLista(busqueda = "", alBuscar = {}, placeholder = "", contador = "Hojas de ruta y resultados de cada visita.", filtros = { PestanasVisitas(1, alCambiarPestana) }, conBusqueda = false) },
        estado = when {
            d.cargando && d.visitas.isEmpty() -> EstadoContenido.Cargando
            porFecha.isEmpty() -> EstadoContenido.Vacio("No hay visitas programadas", detalle = "Marca expedientes en «Planificar» y elige la fecha.", icono = IconosCasos.Mapa)
            else -> EstadoContenido.Listo
        },
        contenido = {
            for ((f, visitas) in porFecha) {
                item(key = "f$f") {
                    Row(Modifier.animateItem().fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(fechaLarga(f), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        BotonContorno("Copiar hoja de ruta", { copiar(f, visitas) })
                    }
                }
                items(visitas, key = { it.id }) { v ->
                    Column(Modifier.animateItem().padding(bottom = 16.dp)) { VisitaProgramada(v, d, alAbrir) }
                }
            }
        },
    )
}
@Composable
private fun VisitaProgramada(visita: Visita, d: Datos, alAbrir: (String) -> Unit) {
    val c = LocalEstudio.current.c
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    // Borrador local: lo escrito se conserva aunque otro usuario guarde algo mientras tanto (RNF-09).
    val borrador = remember(visita.id) {
        mutableStateMapOf<String, BorradorItemVisita>().also { m -> for (i in visita.items) m[i.id] = BorradorItemVisita(i.resultado ?: "", i.hecho) }
    }
    var guardando by remember { mutableStateOf(false) }

    fun guardar() {
        guardando = true
        scope.launch {
            try {
                val n = guardarResultadosVisita(c, visita, borrador.toMap())
                avisar(if (n > 0) "${plural(n, "acción registrada", "acciones registradas")} en los historiales" else "Resultados guardados")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar.")
            } finally {
                guardando = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Text(visita.juzgado, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(
                (visita.sede?.ifEmpty { null }?.let { "$it · " } ?: "") + "${visita.responsable} · ${if (visita.estado == EstadoVisita.REALIZADA) "Realizada" else "Programada"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Lista {
            for (i in visita.items) {
                val e = d.expPorId[i.expedienteId]
                val b = borrador[i.id] ?: BorradorItemVisita("", false)
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(b.hecho, { borrador[i.id] = b.copy(hecho = it) })
                        Column(Modifier.weight(1f).padding(top = 4.dp)) {
                            Text(
                                etiquetaExp(e),
                                Modifier.clickable { e?.let { alAbrir(it.id) } },
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(i.motivo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!i.accionId.isNullOrEmpty()) {
                        Row(Modifier.padding(start = 48.dp)) {
                            Text("Registrado: ", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ExpeditaTema.colores.musgo)
                            Text(i.resultado ?: "", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        pe.expedita.ui.fase2b.CampoTexto(
                            b.resultado,
                            { borrador[i.id] = b.copy(resultado = it) },
                            "Resultado de ${etiquetaExp(e)}",
                            Modifier.padding(start = 48.dp),
                            lineas = 2,
                            maxLineas = 6,
                            marcador = "Resultado: qué dijo el especialista, qué falta…",
                        )
                    }
                }
                Separador()
            }
        }
        if (visita.estado == EstadoVisita.PROGRAMADA) {
            BotonPrimario(if (guardando) "Guardando…" else "Guardar resultados", ::guardar, habilitado = !guardando)
        }
    }
}
