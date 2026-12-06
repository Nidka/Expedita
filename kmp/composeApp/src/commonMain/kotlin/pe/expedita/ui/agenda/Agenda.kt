package pe.expedita.ui.agenda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import pe.expedita.application.EventoAgenda
import pe.expedita.application.enlaceGoogleCalendar
import pe.expedita.application.generarICS
import pe.expedita.domain.Audiencia
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalProgramarAudiencia
import pe.expedita.ui.plataforma.guardarArchivo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.Mono
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.minus
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.EstadoVisita
import pe.expedita.domain.Id
import pe.expedita.domain.plazos.buscarActo
import pe.expedita.domain.shared.diaSemana
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.Datos
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Lista
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import pe.expedita.ui.ClaseAncho
import pe.expedita.ui.LocalClaseAncho
import pe.expedita.ui.componentes.AccionPrincipal
import pe.expedita.ui.componentes.PlantillaCalendario
import pe.expedita.ui.componentes.Semana
import pe.expedita.ui.componentes.VistaCalendario
import pe.expedita.ui.componentes.vistaEfectiva
import pe.expedita.ui.esCompacto
import pe.expedita.ui.fechaCorta
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Seccion
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.mes
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.Iconos

private enum class Clase(val leyenda: String) {
    VENCIDO("Plazo vencido"), PLAZO("Plazo"), PROXIMA("Próxima acción"), AUDIENCIA("Audiencia"), VISITA("Visita"),
}

private class ItemDia(
    val uid: String,
    val clase: Clase,
    val titulo: String,
    val fecha: LocalDate,
    val hora: String? = null,
    val lugar: String? = null,
    val expedienteId: Id? = null,
    val descripcion: String? = null,
) {
    fun aEvento() = EventoAgenda(uid, titulo, descripcion, fecha, hora, lugar)
}

/** Colores (fondo, texto) de cada clase de evento. */
@Composable
private fun estilo(c: Clase): Pair<Color, Color> {
    val x = ExpeditaTema.colores
    val m = MaterialTheme.colorScheme
    return when (c) {
        Clase.VENCIDO -> x.destructivoSuave to m.error
        Clase.PLAZO -> x.advertenciaSuave to x.advertenciaTexto
        Clase.PROXIMA -> m.secondaryContainer to m.onSecondaryContainer
        Clase.AUDIENCIA -> m.primary to m.onPrimary
        Clase.VISITA -> x.infoSuave to x.infoTexto
    }
}

private fun eventos(d: Datos): List<ItemDia> {
    val out = ArrayList<ItemDia>()
    for (n in d.notificaciones) {
        val v = n.vencimiento
        if (n.estado != EstadoNotificacion.PENDIENTE || v == null) continue
        val exp = n.expedienteId?.let { d.expPorId[it] }
        val acto = n.actoId?.let { buscarActo(it) }
        out.add(ItemDia("n-${n.id}", if (v < d.hoy) Clase.VENCIDO else Clase.PLAZO, "Vence: ${acto?.nombre ?: n.asunto} · ${exp?.codigo?.ifEmpty { null } ?: n.numero}", v, expedienteId = exp?.id, descripcion = "${n.asunto}\nExpediente ${n.numero}${acto?.let { "\n${it.norma}" } ?: ""}"))
    }
    for (a in d.acciones) {
        val f = a.proximaFecha
        if (f == null || a.proximaCumplida || a.proxima.isNullOrEmpty()) continue
        val exp = d.expPorId[a.expedienteId]
        out.add(ItemDia("p-${a.id}", if (f < d.hoy) Clase.VENCIDO else Clase.PROXIMA, "${a.proxima} · ${exp?.codigo?.ifEmpty { null } ?: exp?.numero ?: ""}", f, expedienteId = a.expedienteId, descripcion = "Expediente ${exp?.numero ?: ""}\nÚltima acción: ${a.tipo.texto}"))
    }
    for (au in d.audiencias) {
        if (au.estado != EstadoAudiencia.PROGRAMADA) continue
        val exp = d.expPorId[au.expedienteId]
        out.add(ItemDia("a-${au.id}", Clase.AUDIENCIA, "Audiencia de ${au.tipo.texto.lowercase()} · ${exp?.codigo?.ifEmpty { null } ?: exp?.numero ?: ""}", au.fecha, au.hora, au.lugar, au.expedienteId, "Expediente ${exp?.numero ?: ""}\nModalidad: ${au.modalidad.valor}${au.responsable?.ifEmpty { null }?.let { "\nAbogado: $it" } ?: ""}"))
    }
    for (v in d.visitas) {
        if (v.estado != EstadoVisita.PROGRAMADA) continue
        out.add(ItemDia("v-${v.id}", Clase.VISITA, "Visita: ${v.juzgado}", v.fecha, lugar = v.sede))
    }
    return out.sortedWith(compareBy({ it.fecha }, { it.hora ?: "" }))
}

/** Mes que se está mirando (primer día del mes). */
class AgendaEstado(hoy: LocalDate) {
    private val _mes = MutableStateFlow(LocalDate(hoy.year, hoy.month, 1))
    val mes: StateFlow<LocalDate> = _mes
    private val inicio = LocalDate(hoy.year, hoy.month, 1)
    fun mover(delta: Int) = _mes.update { it.plus(delta, DateTimeUnit.MONTH) }
    fun hoy() { _mes.value = inicio }
}

@Composable
fun PantallaAgenda(alAbrir: (String) -> Unit, suscribirAlInicio: Boolean = false) {
    val d by LocalEstudio.current.datos.collectAsState()
    val avisar = LocalAvisar.current
    val uri = LocalUriHandler.current
    val programar = LocalProgramarAudiencia.current
    var editando by remember { mutableStateOf<Audiencia?>(null) }
    var suscribir by remember { mutableStateOf(suscribirAlInicio) }
    var vista by remember { mutableStateOf(VistaCalendario.MES) }
    var ancla by remember { mutableStateOf(d.hoy) }
    val items = remember(d) { eventos(d) }
    val proximas = remember(d) {
        d.audiencias.filter { it.fecha >= d.hoy }.sortedWith(compareBy({ it.fecha }, { it.hora ?: "" }))
    }
    val efectiva = vistaEfectiva(vista)
    val lunes = remember(ancla) { sumarDias(ancla, -((diaSemana(ancla) + 6) % 7)) }

    fun exportar() {
        val futuros = items.filter { it.fecha >= d.hoy }
        if (futuros.isEmpty()) return avisar("No hay plazos ni audiencias pendientes.")
        val ics = generarICS(futuros.map { it.aEvento() }, "Expedita · ${d.sesion.orgNombre}")
        if (guardarArchivo("expedita-plazos-${d.hoy}.ics", "text/calendar", ics.encodeToByteArray())) {
            avisar("${futuros.size} eventos exportados. Ábrelo para agregarlos a Google Calendar u Outlook.")
        } else {
            avisar("La descarga de archivos todavía no está disponible en esta plataforma.")
        }
    }

    fun mover(delta: Int) {
        ancla = if (efectiva == VistaCalendario.SEMANA) sumarDias(ancla, 7 * delta)
        else LocalDate(ancla.year, ancla.month, 1).plus(delta, DateTimeUnit.MONTH)
    }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            PlantillaCalendario(
                titulo = "Agenda",
                rango = if (efectiva == VistaCalendario.SEMANA) "${fechaCorta(lunes)} – ${fechaCorta(sumarDias(lunes, 6))}" else mes(ancla),
                alAnterior = { mover(-1) },
                alHoy = { ancla = d.hoy },
                alSiguiente = { mover(1) },
                vista = vista,
                alCambiarVista = { vista = it },
                accion = AccionPrincipal("Programar audiencia", { programar(null) }, Iconos.Registrar),
                leyenda = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Leyenda()
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotonTexto("Ver en mi calendario…", { suscribir = true })
                            BotonTexto("Descargar archivo .ics", ::exportar)
                        }
                    }
                },
                contenido = { v -> pe.expedita.ui.componentes.ConEsqueleto(d.cargando && d.expedientes.isEmpty(), { pe.expedita.ui.componentes.EsqueletoAgenda() }) {
                    Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                        if (esCompacto()) Semana(d, { ancla = d.hoy })
                        AnimatedContent(v, transitionSpec = { fadeIn(tweenCorto()) togetherWith fadeOut(tweenCorto()) }, label = "vistaAgenda") { actual ->
                            Calendario(d, items, ancla, lunes, actual, alAbrir)
                        }
                        Seccion("Próximas audiencias") {
                            if (proximas.isEmpty()) {
                                EstadoVacio("No hay audiencias programadas", icono = Iconos.Agenda, detalle = "Aparecerán aquí cuando las programes.")
                            } else {
                                Lista {
                                    for (a in proximas) {
                                        Row(Modifier.fillMaxWidth().clickable { alAbrir(a.expedienteId) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    "${fecha(a.fecha)}${a.hora?.let { " · $it" } ?: ""} — Audiencia de ${a.tipo.texto.lowercase()}",
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Mono(etiquetaExp(d.expPorId[a.expedienteId]), color = ExpeditaTema.colores.grafito)
                                                    Text(
                                                        " · ${a.modalidad.valor} · ${a.estado.valor}${a.lugar?.let { " · $it" } ?: ""}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = ExpeditaTema.colores.grafito,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            items.firstOrNull { it.uid == "a-${a.id}" }?.let { ev ->
                                                BotonTexto("Google Calendar", { uri.openUri(enlaceGoogleCalendar(ev.aEvento())) })
                                            }
                                            BotonTexto("Editar", { editando = a })
                                        }
                                        Separador()
                                    }
                                }
                            }
                        }
                    }
                } },
            )
        }
    }
    if (suscribir) SuscribirCalendario(alCerrar = { suscribir = false })
    editando?.let { DialogoAudiencia(alCerrar = { editando = null }, existente = it) }
}

@Composable
private fun Leyenda() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (c in Clase.entries) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(estilo(c).first))
                Text(c.leyenda, style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
            Text("Día inhábil", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Calendario(d: Datos, items: List<ItemDia>, ancla: LocalDate, lunes: LocalDate, vista: VistaCalendario, alAbrir: (String) -> Unit) {
    val porDia = remember(items) { items.groupBy { it.fecha } }
    val primero = LocalDate(ancla.year, ancla.month, 1)

    if (vista == VistaCalendario.LISTA || vista == VistaCalendario.SEMANA && esCompactoOMedio()) {
        // Lista agrupada por día: el mes, o los siete días de la semana.
        val dias = if (vista == VistaCalendario.SEMANA) List(7) { sumarDias(lunes, it) }
        else List(42) { sumarDias(primero, -((diaSemana(primero) + 6) % 7) + it) }
            .filter { it.month == primero.month && it.year == primero.year && (porDia[it]?.isNotEmpty() == true || !d.calendario.esHabil(it)) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (dias.isEmpty()) EstadoVacio("Sin eventos este mes", icono = Iconos.Agenda, detalle = "Los plazos, audiencias y visitas aparecerán aquí.")
            for (f in dias) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row {
                        Text(
                            fechaLarga(f),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (f == d.hoy) ExpeditaTema.colores.sello else MaterialTheme.colorScheme.onSurface,
                        )
                        d.calendario.motivoInhabil(f)?.let {
                            Text("  ($it)", style = MaterialTheme.typography.labelSmall, color = ExpeditaTema.colores.grafito)
                        }
                    }
                    for (i in porDia[f].orEmpty()) EventoChip(i, alAbrir, Modifier.fillMaxWidth(), compacto = false)
                }
            }
        }
        return
    }
    val semanas = if (vista == VistaCalendario.SEMANA) listOf(List(7) { sumarDias(lunes, it) })
    else List(42) { sumarDias(primero, -((diaSemana(primero) + 6) % 7) + it) }.chunked(7).filter { s -> s.any { it.month == primero.month } }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            for (n in listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")) {
                Text(n, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(BorderStroke(1.dp, ExpeditaTema.colores.linea), RoundedCornerShape(8.dp))) {
            for (semana in semanas) {
                Row(Modifier.fillMaxWidth()) {
                    for (f in semana) Celda(d, f, vista == VistaCalendario.SEMANA || f.month == primero.month, porDia[f].orEmpty(), alAbrir, Modifier.weight(1f), alto = if (vista == VistaCalendario.SEMANA) 240.dp else 96.dp)
                }
            }
        }
    }
}

@Composable
private fun esCompactoOMedio(): Boolean = LocalClaseAncho.current <= ClaseAncho.MEDIO

@Composable
private fun Celda(d: Datos, f: LocalDate, delMes: Boolean, lista: List<ItemDia>, alAbrir: (String) -> Unit, modifier: Modifier, alto: androidx.compose.ui.unit.Dp = 96.dp) {
    val inhabil = !d.calendario.esHabil(f)
    val motivo = d.calendario.motivoInhabil(f)
    val fondo = when {
        !delMes -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        inhabil -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    Column(
        modifier.heightIn(min = alto).background(fondo).border(0.5.dp, ExpeditaTema.colores.linea).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(if (f == d.hoy) MaterialTheme.colorScheme.primary else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    f.day.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (f == d.hoy) MaterialTheme.colorScheme.onPrimary else if (delMes) MaterialTheme.colorScheme.onSurface else ExpeditaTema.colores.grafito,
                )
            }
            if (motivo != null) Text(motivo, style = MaterialTheme.typography.labelSmall, color = ExpeditaTema.colores.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        for (i in lista.take(3)) EventoChip(i, alAbrir, Modifier.fillMaxWidth(), compacto = true)
        if (lista.size > 3) Text("+${lista.size - 3} más", style = MaterialTheme.typography.labelSmall, color = ExpeditaTema.colores.grafito)
    }
}

@Composable
private fun EventoChip(i: ItemDia, alAbrir: (String) -> Unit, modifier: Modifier, compacto: Boolean) {
    val (fondo, tinta) = estilo(i.clase)
    Text(
        "${i.hora?.let { if (compacto) "$it " else "$it · " } ?: ""}${i.titulo}",
        modifier
            .clip(RoundedCornerShape(if (compacto) 4.dp else 8.dp))
            .background(fondo)
            .then(if (i.expedienteId != null) Modifier.clickable { alAbrir(i.expedienteId) } else Modifier)
            .padding(horizontal = if (compacto) 4.dp else 8.dp, vertical = if (compacto) 1.dp else 6.dp),
        color = tinta,
        style = if (compacto) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
        maxLines = if (compacto) 1 else 3,
        overflow = TextOverflow.Ellipsis,
    )
}
