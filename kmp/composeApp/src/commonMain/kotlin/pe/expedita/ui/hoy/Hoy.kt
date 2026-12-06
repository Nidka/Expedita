package pe.expedita.ui.hoy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.application.casosuso.CambiosAccion
import pe.expedita.application.casosuso.Campo
import pe.expedita.application.casosuso.editarAccion
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.agenda.Pendiente
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.agenda.TipoPendiente
import pe.expedita.domain.agenda.calcularPendientes
import pe.expedita.domain.agenda.colaRonda
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.Datos
import pe.expedita.ui.LocalNavegar
import pe.expedita.ui.ayuda.BotonAyuda
import pe.expedita.ui.ayuda.TEXTO_PASO
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.primerospasos.BarraProgreso
import pe.expedita.ui.primerospasos.rememberGuia
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalSnackbar
import pe.expedita.ui.RutaAgenda
import pe.expedita.ui.RutaBandeja
import pe.expedita.ui.RutaRonda
import pe.expedita.ui.RutaVisitas
import pe.expedita.ui.componentes.Contador
import pe.expedita.ui.componentes.LeyendaPunto
import pe.expedita.ui.componentes.Semana
import pe.expedita.ui.RutaExpedientes
import pe.expedita.ui.RutaRegistrar
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Fila
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Seccion
import pe.expedita.ui.componentes.Vence
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.fechaCorta
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.fechaMuyCorta
import pe.expedita.ui.plural
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.Iconos

private fun tipoTexto(t: TipoPendiente) = when (t) {
    TipoPendiente.NOTIFICACION -> "Notificación"
    TipoPendiente.PROXIMA -> "Próxima acción"
    TipoPendiente.AUDIENCIA -> "Audiencia"
    TipoPendiente.VISITA -> "Visita"
    TipoPendiente.ABANDONO -> "Riesgo de abandono"
    TipoPendiente.SIN_MOVIMIENTO -> "Sin movimiento"
}

private fun saludo(): String {
    val h = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
    return if (h < 12) "Buenos días" else if (h < 19) "Buenas tardes" else "Buenas noches"
}

private fun esSeguimiento(p: Pendiente) = p.tipo == TipoPendiente.ABANDONO || p.tipo == TipoPendiente.SIN_MOVIMIENTO

private class Estado(val pose: Pose, val texto: String)

/** «Hoy»: qué toca hoy, con los pendientes calculados por el dominio (agenda/QueTocaHoy). */
@Composable
fun PantallaHoy(alAbrir: (String) -> Unit, alIr: (Any) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val amplio = LocalAnchoAmplio.current

    val resultado = remember(d) { calcularPendientes(d.snapshot, d.contexto) }
    val pendientes = resultado.pendientes
    val vencidos = pendientes.filter { !esSeguimiento(it) && it.severidad == Severidad.VENCIDO }
    val semana = pendientes.filter { !esSeguimiento(it) && it.severidad != Severidad.VENCIDO }
    val seguimiento = pendientes.filter(::esSeguimiento)
    val ultimas = remember(d.acciones) {
        d.acciones.sortedWith(compareByDescending<pe.expedita.domain.Accion> { it.fecha }.thenByDescending { it.creadoEn }).take(5)
    }
    val audiencias = remember(d.audiencias, d.hoy) {
        d.audiencias.filter { it.estado == EstadoAudiencia.PROGRAMADA && it.fecha >= d.hoy }
            .sortedWith(compareBy({ it.fecha }, { it.hora ?: "" })).take(5)
    }
    val porRevisar = remember(d.expedientes, d.hoy) { colaRonda(d.expedientes, d.hoy, 7).size }
    val urgentes = semana.count { it.severidad == Severidad.URGENTE }
    val estado = when {
        d.cargando -> Estado(Pose.CORRIENDO, "Revisando expedientes…")
        vencidos.isNotEmpty() -> Estado(Pose.ENOJADO, "Tienes ${plural(vencidos.size, "asunto vencido", "asuntos vencidos")}. Empieza por ahí.")
        urgentes > 0 -> Estado(Pose.ALERTA, "Nada vencido, pero ${plural(urgentes, "asunto vence", "asuntos vencen")} en 3 días hábiles o menos.")
        semana.isNotEmpty() -> Estado(Pose.SALUDANDO, "Nada vencido. ${plural(semana.size, "asunto vence", "asuntos vencen")} esta semana.")
        else -> Estado(Pose.DURMIENDO, "Todo al día. Michi aprovecha para dormir.")
    }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Pagina {
                Column(verticalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                    Encabezado(d, estado, amplio)
                    TarjetaGuia(alNavegar = LocalNavegar.current)
                    Resumen(resultado.indicadores.notificacionesPendientes, resultado.indicadores.plazosVencidos, resultado.indicadores.plazosPorVencer, resultado.indicadores.sinMovimiento, porRevisar, d.cargando, alIr)
                    Seccion(
                        "Próximos 7 días",
                        accion = {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                LeyendaPunto(ExpeditaTema.colores.ocre, "Plazos"); LeyendaPunto(ExpeditaTema.colores.azulPj, "Audiencias"); LeyendaPunto(ExpeditaTema.colores.exito, "Visitas")
                            }
                        },
                    ) { Semana(d, { alIr(RutaAgenda()) }) }
                    if (amplio) {
                        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                                ColumnaPrincipal(d, vencidos, semana, seguimiento, alAbrir, alIr, alRegistrar)
                            }
                            Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                                ColumnaLateral(d, audiencias, ultimas, alAbrir, alIr)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                            ColumnaPrincipal(d, vencidos, semana, seguimiento, alAbrir, alIr, alRegistrar)
                            ColumnaLateral(d, audiencias, ultimas, alAbrir, alIr)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Encabezado(d: Datos, estado: Estado, amplio: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "${saludo()}, ${d.sesion.miembro.nombre.substringBefore(' ')}",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                "${fechaLarga(d.hoy)}. ${estado.texto}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BotonAyuda("hoy", LocalNavegar.current)
        }
        Michi(estado.pose, Modifier.size(if (amplio) 120.dp else 72.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Resumen(notificaciones: Int, vencidos: Int, porVencer: Int, sinMov: Int, porRevisar: Int, cargando: Boolean, alIr: (Any) -> Unit) {
    if (cargando) return
    class Dato(val etiqueta: String, val valor: Int, val destino: Any?, val rojo: Boolean = false, val ambar: Boolean = false)
    val datos = listOf(
        Dato("notificaciones pendientes", notificaciones, RutaBandeja(), ambar = true),
        Dato("plazos vencidos", vencidos, RutaAgenda(), rojo = true),
        Dato("vencen en 3 días hábiles", porVencer, RutaAgenda(), ambar = true),
        Dato("sin movimiento", sinMov, RutaExpedientes()),
        Dato("por revisar en el CEJ", porRevisar, RutaRonda),
    ).filter { it.valor > 0 }
    if (datos.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (v in datos) {
            Row(
                Modifier.then(if (v.destino != null) Modifier.clickable { alIr(v.destino) } else Modifier),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Contador(
                    v.valor,
                    color = if (v.rojo) MaterialTheme.colorScheme.error else if (v.ambar) ExpeditaTema.colores.advertenciaTexto else MaterialTheme.colorScheme.onSurface,
                )
                Text(v.etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ColumnaPrincipal(
    d: Datos,
    vencidos: List<Pendiente>,
    semana: List<Pendiente>,
    seguimiento: List<Pendiente>,
    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
    alRegistrar: (RutaRegistrar) -> Unit,
) {
    when {
        d.cargando -> Text("Cargando…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        vencidos.isEmpty() && semana.isEmpty() && seguimiento.isEmpty() ->
            EstadoVacio("Nada pendiente hoy", Pose.FELIZ, texto = "Todos los plazos están al día.")
        else -> {
            Bloque("Vencidos", vencidos, d, alAbrir, alRegistrar, alIr = alIr)
            Bloque("Por vencer", semana, d, alAbrir, alRegistrar, alIr = alIr)
            Bloque("Seguimiento", seguimiento, d, alAbrir, alRegistrar, max = 6, alIr = alIr, accion = { TextButton({ alIr(RutaVisitas) }) { Text("Planificar visitas") } })
        }
    }
}

@Composable
private fun Bloque(titulo: String, items: List<Pendiente>, d: Datos, alAbrir: (String) -> Unit, alRegistrar: (RutaRegistrar) -> Unit, max: Int? = null, alIr: (Any) -> Unit, accion: @Composable (() -> Unit)? = null) {
    if (items.isEmpty()) return
    val visibles = if (max != null) items.take(max) else items
    Seccion(titulo, cantidad = items.size, accion = accion) {
        Lista { for (p in visibles) FilaPendiente(p, d, alAbrir, alIr, alRegistrar) }
        if (max != null && items.size > max) {
            Text(
                "y ${plural(items.size - max, "expediente más", "expedientes más")}.",
                Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FilaPendiente(p: Pendiente, d: Datos, alAbrir: (String) -> Unit, alIr: (Any) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val conPlazo = (p.tipo == TipoPendiente.NOTIFICACION || p.tipo == TipoPendiente.PROXIMA) && p.fecha != null
    val idClave = p.clave.drop(2)
    Fila(
        titulo = p.titulo,
        estado = p.severidad,
        subtitulo = if (conPlazo || p.fecha == null) "${tipoTexto(p.tipo)} · ${p.detalle}" else p.detalle,
        fin = {
            val f = p.fecha
            if (conPlazo && f != null) {
                Vence(f, d.hoy, d.calendario.habilesEntre(d.hoy, f))
            } else if (f != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(fechaCorta(f), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    Text(tipoTexto(p.tipo), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        rapidas = {
            when {
                p.tipo == TipoPendiente.PROXIMA && p.fecha != null -> RapidasProxima(idClave, p.fecha!!, d)
                p.tipo == TipoPendiente.NOTIFICACION -> IconButton({ alRegistrar(RutaRegistrar(notificacionId = idClave)) }) {
                    Icon(Iconos.Registrar, contentDescription = "Registrar la acción que la atiende")
                }
            }
        },
        alPulsar = p.expedienteId?.let { id -> { alAbrir(id) } }
            ?: { alIr(if (p.tipo == TipoPendiente.VISITA) RutaVisitas else RutaAgenda()) },
    )
}

/** Hecho y posponer para una próxima acción, sin abrir formularios. */
@Composable
private fun RapidasProxima(accionId: String, fecha: LocalDate, d: Datos) {
    val c = LocalEstudio.current.c
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }

    fun avisar(mensaje: String, deshacer: (suspend () -> Unit)? = null) {
        scope.launch {
            val r = snackbar.showSnackbar(mensaje, actionLabel = if (deshacer != null) "Deshacer" else null, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed && deshacer != null) runCatching { deshacer() }
        }
    }

    fun intentar(bloque: suspend () -> Unit) {
        scope.launch {
            try { bloque() } catch (e: ErrorDeNegocio) { snackbar.showSnackbar(e.message ?: "No se pudo guardar.") }
            catch (e: Exception) { snackbar.showSnackbar(e.message ?: "No se pudo guardar.") }
        }
    }

    IconButton({
        intentar {
            editarAccion(c, accionId, CambiosAccion(proximaCumplida = true))
            avisar("Marcada como hecha") { editarAccion(c, accionId, CambiosAccion(proximaCumplida = false)) }
        }
    }) { Icon(Iconos.Check, contentDescription = "Marcar como hecha") }
    Box {
        IconButton({ menu = true }) { Icon(Iconos.Posponer, contentDescription = "Posponer") }
        DropdownMenu(menu, { menu = false }) {
            for (n in listOf(1, 3, 5, 10)) {
                DropdownMenuItem(
                    text = { Text(if (n == 1) "1 día hábil" else "$n días hábiles") },
                    onClick = {
                        menu = false
                        // Se pospone desde hoy si ya venció; si no, desde su fecha
                        val nueva = d.calendario.sumarHabiles(if (fecha < d.hoy) d.hoy else fecha, n)
                        intentar {
                            editarAccion(c, accionId, CambiosAccion(proximaFecha = Campo(nueva)))
                            avisar("Pospuesta al ${fechaCorta(nueva)}") { editarAccion(c, accionId, CambiosAccion(proximaFecha = Campo(fecha))) }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ColumnaLateral(
    d: Datos,
    audiencias: List<pe.expedita.domain.Audiencia>,
    ultimas: List<pe.expedita.domain.Accion>,
    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
) {
    Seccion(
        "Audiencias",
        cantidad = audiencias.size.takeIf { it > 0 },
        accion = { TextButton({ alIr(RutaAgenda()) }) { Text("Ver agenda") } },
    ) {
        if (audiencias.isEmpty()) {
            Text("Sin audiencias programadas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Lista {
                for (a in audiencias) {
                    Row(
                        Modifier.fillMaxWidth().clickable { alAbrir(a.expedienteId) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.width(68.dp)) {
                            Text(fechaMuyCorta(a.fecha), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                            Text(a.hora ?: "Sin hora", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(a.tipo.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${etiquetaExp(d.expPorId[a.expedienteId])} · ${a.modalidad.valor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    pe.expedita.ui.componentes.Separador()
                }
            }
        }
    }
    Seccion("Últimas acciones") {
        if (ultimas.isEmpty()) {
            Text("Aún no hay acciones registradas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                for (a in ultimas) {
                    Row(Modifier.clickable { alAbrir(a.expedienteId) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(ExpeditaTema.colores.ocre))
                        Column {
                            Text(a.tipo.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                "${fecha(a.fecha)} · ${a.responsable} · ${etiquetaExp(d.expPorId[a.expedienteId])}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
    OutlinedButton({ alIr(RutaBandeja(nueva = true)) }, Modifier.fillMaxWidth()) { Text("Nueva notificación") }
}

/** Tarjeta de primeros pasos (Inicio.tsx): se muestra mientras la guía no esté completa ni oculta. */
@Composable
private fun TarjetaGuia(alNavegar: (String) -> Unit) {
    val g = rememberGuia()
    if (g.completo || g.oculta) return
    val sig = g.siguiente
    val texto = sig?.let { TEXTO_PASO[it.id.id] }
    Tarjeta {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Primeros pasos · ${g.hechos} de ${g.total}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            BarraProgreso(g.hechos, g.total)
            if (texto != null) {
                Text("Siguiente: ${texto.titulo}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ alNavegar("/primeros-pasos") }) { Text("Continuar") }
                TextButton({ g.ocultar(true) }) { Text("Ocultar") }
            }
        }
    }
}
