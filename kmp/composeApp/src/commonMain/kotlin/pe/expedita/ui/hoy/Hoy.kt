package pe.expedita.ui.hoy

import pe.expedita.ui.esCompacto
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import pe.expedita.application.Cambios
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.application.casosuso.CambiosAccion
import pe.expedita.application.casosuso.Campo
import pe.expedita.application.casosuso.editarAccion
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.agenda.Pendiente
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.agenda.TipoPendiente
import pe.expedita.domain.agenda.calcularPendientes
import pe.expedita.domain.agenda.colaRonda
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.ui.Datos
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalNavegar
import pe.expedita.ui.LocalSnackbar
import pe.expedita.ui.RutaAgenda
import pe.expedita.ui.RutaBandeja
import pe.expedita.ui.RutaExpedientes
import pe.expedita.ui.RutaRegistrar
import pe.expedita.ui.RutaRonda
import pe.expedita.ui.RutaVisitas
import pe.expedita.ui.ayuda.TEXTO_PASO
import pe.expedita.ui.bandeja.DefinirPlazo
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.CapturaRapida
import pe.expedita.ui.componentes.Contador
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.Fila
import pe.expedita.ui.componentes.FilaPlazo
import pe.expedita.ui.componentes.LeyendaPunto
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Seccion
import pe.expedita.ui.componentes.Semana
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.componentes.TipoPlazo
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.fechaCorta
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.fechaMuyCorta
import pe.expedita.ui.plural
import pe.expedita.ui.primerospasos.BarraProgreso
import pe.expedita.ui.primerospasos.rememberGuia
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

private fun cantidadEnPalabras(n: Int): String = when (n) {
    1 -> "Una cosa"
    2 -> "Dos cosas"
    3 -> "Tres cosas"
    4 -> "Cuatro cosas"
    5 -> "Cinco cosas"
    6 -> "Seis cosas"
    7 -> "Siete cosas"
    8 -> "Ocho cosas"
    9 -> "Nueve cosas"
    else -> "$n cosas"
}

/** Resumen en una frase, calculado con los pendientes de hoy. */
private fun resumen(cargando: Boolean, vencidos: Int, hoy: Int, otros: Int): String = when {
    cargando -> "Revisando tus expedientes…"
    vencidos + hoy == 0 && otros == 0 -> "Todo al día."
    vencidos + hoy == 0 -> "Nada urgente hoy. Lo demás está en orden."
    else -> {
        val n = vencidos + hoy
        val base = "${cantidadEnPalabras(n)} que atender hoy."
        val venc = when {
            vencidos == 0 -> ""
            vencidos == n && n == 1 -> " Ya venció."
            vencidos == n -> " Ya vencieron."
            vencidos == 1 -> " Una ya venció."
            else -> " $vencidos ya vencieron."
        }
        "$base$venc Lo demás está en orden."
    }
}

/** Estado de plazo (tipo y frase) de un pendiente. */
private fun estadoDe(p: Pendiente, d: Datos): Pair<TipoPlazo, String> {
    val f = p.fecha ?: return TipoPlazo.PROXIMO to tipoTexto(p.tipo)
    val conPlazo = p.tipo == TipoPendiente.NOTIFICACION || p.tipo == TipoPendiente.PROXIMA
    val naturales = diferenciaDias(d.hoy, f)
    return when {
        naturales < 0 -> TipoPlazo.VENCIDO to when {
            naturales == -1 -> "Vencido ayer"
            else -> "Vencido hace ${-naturales} días"
        }
        naturales == 0 -> TipoPlazo.HOY to (if (conPlazo) "Vence hoy" else "Hoy · ${tipoTexto(p.tipo)}")
        conPlazo -> {
            val h = d.calendario.habilesEntre(d.hoy, f)
            TipoPlazo.PROXIMO to "${fechaCorta(f)} · faltan ${plural(h, "día hábil", "días hábiles")}"
        }
        else -> TipoPlazo.PROXIMO to "${fechaCorta(f)} · ${tipoTexto(p.tipo)}"
    }
}

/** «Hoy»: qué toca hoy, con los pendientes calculados por el dominio (agenda/QueTocaHoy). */
@Composable
fun PantallaHoy(alAbrir: (String) -> Unit, alIr: (Any) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val amplio = LocalAnchoAmplio.current

    val resultado = remember(d) { calcularPendientes(d.snapshot, d.contexto) }
    val pendientes = resultado.pendientes
    val seguimiento = pendientes.filter(::esSeguimiento)
    val activos = pendientes.filter { !esSeguimiento(it) }
    val vencidos = activos.filter { it.severidad == Severidad.VENCIDO }
    val ahora = activos.filter { it.severidad == Severidad.VENCIDO || it.fecha == d.hoy }
    val proximos = activos.filter { it !in ahora }
    val ultimas = remember(d.acciones) {
        d.acciones.sortedWith(compareByDescending<pe.expedita.domain.Accion> { it.fecha }.thenByDescending { it.creadoEn }).take(5)
    }
    val audiencias = remember(d.audiencias, d.hoy) {
        d.audiencias.filter { it.estado == EstadoAudiencia.PROGRAMADA && it.fecha >= d.hoy }
            .sortedWith(compareBy({ it.fecha }, { it.hora ?: "" })).take(5)
    }
    val nuevas = remember(d.notificaciones) {
        d.notificaciones
            .filter { it.estado == EstadoNotificacion.PENDIENTE && (it.origen == OrigenNotificacion.GMAIL || it.vencimiento == null) }
            .sortedByDescending { it.creadoEn }.take(3)
    }
    val porRevisar = remember(d.expedientes, d.hoy) { colaRonda(d.expedientes, d.hoy, 7).size }
    var definiendo by remember { mutableStateOf<Notificacion?>(null) }

    val nombre = d.sesion.miembro.nombre.substringBefore(' ')
    val titulo = if (nombre.isBlank()) "${saludo()}." else "${saludo()}, $nombre."
    val vacio = !d.cargando && ahora.isEmpty() && proximos.isEmpty() && seguimiento.isEmpty()

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Pagina {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                    EncabezadoPagina(
                        titulo,
                        resumen(d.cargando, vencidos.size, ahora.size - vencidos.size, proximos.size + seguimiento.size),
                        acciones = { BotonPrimario("Registrar acción", { alRegistrar(RutaRegistrar()) }, icono = Iconos.Registrar) },
                        ayuda = "hoy",
                        fecha = fechaLarga(d.hoy),
                    )
                    CapturaRapida({ alRegistrar(RutaRegistrar()) })
                    if (amplio) {
                        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                                ColumnaPrincipal(d, ahora, proximos, seguimiento, vacio, alAbrir, alIr, alRegistrar)
                            }
                            Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                                ColumnaLateral(d, nuevas, audiencias, ultimas, alAbrir, alIr, alRegistrar) { definiendo = it }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                            ColumnaPrincipal(d, ahora, proximos, seguimiento, vacio, alAbrir, alIr, alRegistrar)
                            ColumnaLateral(d, nuevas, audiencias, ultimas, alAbrir, alIr, alRegistrar) { definiendo = it }
                        }
                    }
                    if (!d.cargando) {
                        val i = resultado.indicadores
                        Resumen(i.notificacionesPendientes, i.plazosVencidos, i.plazosPorVencer, i.sinMovimiento, porRevisar, alIr)
                    }
                    TarjetaGuia(alNavegar = LocalNavegar.current)
                }
            }
        }
    }
    definiendo?.let { DefinirPlazo(it, alCerrar = { definiendo = null }) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Resumen(notificaciones: Int, vencidos: Int, porVencer: Int, sinMov: Int, porRevisar: Int, alIr: (Any) -> Unit) {
    class Dato(val etiqueta: String, val valor: Int, val destino: Any?, val rojo: Boolean = false, val ambar: Boolean = false)
    val x = ExpeditaTema.colores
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
                Contador(v.valor, color = if (v.rojo) x.lacre else if (v.ambar) x.ambarTexto else MaterialTheme.colorScheme.onSurface)
                Text(v.etiqueta, style = MaterialTheme.typography.bodyMedium, color = x.grafito)
            }
        }
    }
}

@Composable
private fun ColumnaPrincipal(
    d: Datos,
    ahora: List<Pendiente>,
    proximos: List<Pendiente>,
    seguimiento: List<Pendiente>,
    vacio: Boolean,
    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
    alRegistrar: (RutaRegistrar) -> Unit,
) {
    val x = ExpeditaTema.colores
    if (d.cargando) {
        Text("Cargando…", color = x.grafito)
        return
    }
    if (ahora.isNotEmpty()) {
        Seccion("Atender ahora", cantidad = ahora.size) {
            ListaPlazos { for (p in ahora) FilaPendiente(p, d, alAbrir, alIr, alRegistrar) }
        }
    }
    Seccion(
        "Esta semana",
        accion = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LeyendaPunto(x.ambarPunto, "Plazos"); LeyendaPunto(x.sello, "Audiencias"); LeyendaPunto(x.musgo, "Visitas")
            }
        },
    ) {
        Semana(d, { alIr(RutaAgenda()) })
        if (proximos.isNotEmpty()) ListaPlazos { for (p in proximos) FilaPendiente(p, d, alAbrir, alIr, alRegistrar) }
    }
    if (vacio) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Michi(Pose.FELIZ, Modifier.size(96.dp))
            Text("Todo en orden.", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text("No tienes plazos pendientes. Michi aprovecha para dormir.", style = MaterialTheme.typography.bodyMedium, color = x.grafito, textAlign = TextAlign.Center)
        }
    }
    if (seguimiento.isNotEmpty()) {
        val max = 6
        Seccion("Seguimiento", cantidad = seguimiento.size, accion = { BotonTexto("Planificar visitas", { alIr(RutaVisitas) }) }) {
            Lista { for (p in seguimiento.take(max)) FilaSeguimiento(p, alAbrir, alIr) }
            if (seguimiento.size > max) {
                Text(
                    "y ${plural(seguimiento.size - max, "expediente más", "expedientes más")}.",
                    Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = x.grafito,
                )
            }
        }
    }
}

/** En escritorio, las filas de plazo se agrupan en una lista con borde; en celular cada una es su tarjeta. */
@Composable
private fun ListaPlazos(contenido: @Composable () -> Unit) {
    if (!esCompacto()) Lista { contenido() }
    else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { contenido() }
}

@Composable
private fun FilaSeguimiento(p: Pendiente, alAbrir: (String) -> Unit, alIr: (Any) -> Unit) {
    Fila(
        titulo = p.titulo,
        estado = p.severidad,
        subtitulo = p.detalle,
        alPulsar = p.expedienteId?.let { id -> { alAbrir(id) } } ?: { alIr(RutaAgenda()) },
    )
}

@Composable
private fun FilaPendiente(p: Pendiente, d: Datos, alAbrir: (String) -> Unit, alIr: (Any) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val (tipo, texto) = estadoDe(p, d)
    val conPlazo = (p.tipo == TipoPendiente.NOTIFICACION || p.tipo == TipoPendiente.PROXIMA) && p.fecha != null
    val exp = p.expedienteId?.let { d.expPorId[it] }
    val abrir: () -> Unit = p.expedienteId?.let { id -> { alAbrir(id) } }
        ?: { alIr(if (p.tipo == TipoPendiente.VISITA) RutaVisitas else RutaAgenda()) }
    FilaPlazo(
        tipo = tipo,
        textoEstado = texto,
        titulo = p.titulo,
        expediente = exp?.let { etiquetaExp(it) },
        juzgado = if (exp != null || !conPlazo) (if (exp != null) tipoTexto(p.tipo) else "${tipoTexto(p.tipo)} · ${p.detalle}") else p.detalle,
        alPulsar = abrir,
        acciones = {
            val anchas = esCompacto()
            when {
                p.tipo == TipoPendiente.PROXIMA && p.fecha != null -> AccionesProxima(p.clave.drop(2), p.fecha!!, d, anchas)
                p.tipo == TipoPendiente.NOTIFICACION -> AccionesNotificacion(p.clave.drop(2), d, anchas) { alRegistrar(RutaRegistrar(notificacionId = p.clave.drop(2))) }
                else -> BotonContorno("Abrir", abrir, if (anchas) Modifier.fillMaxWidth() else Modifier)
            }
        },
    )
}

/** Avisos con «Deshacer» y manejo de errores, compartidos por las acciones rápidas. */
private class Avisos(val snackbar: androidx.compose.material3.SnackbarHostState, val scope: kotlinx.coroutines.CoroutineScope) {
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
}

/** Hecho y posponer para una próxima acción, sin abrir formularios. */
@Composable
private fun AccionesProxima(accionId: String, fecha: LocalDate, d: Datos, anchas: Boolean) {
    val c = LocalEstudio.current.c
    val avisos = Avisos(LocalSnackbar.current, rememberCoroutineScope())
    var menu by remember { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = if (anchas) Modifier.fillMaxWidth() else Modifier) {
        BotonContorno(
            "Hecho",
            {
                avisos.intentar {
                    editarAccion(c, accionId, CambiosAccion(proximaCumplida = true))
                    avisos.avisar("Marcada como hecha") { editarAccion(c, accionId, CambiosAccion(proximaCumplida = false)) }
                }
            },
            if (anchas) Modifier.weight(1f) else Modifier,
            icono = Iconos.Check,
        )
        Box(if (anchas) Modifier.weight(1f) else Modifier) {
            BotonContorno("Posponer", { menu = true }, if (anchas) Modifier.fillMaxWidth() else Modifier)
            DropdownMenu(menu, { menu = false }) {
                for (n in listOf(1, 3, 5, 10)) {
                    DropdownMenuItem(
                        text = { Text(if (n == 1) "1 día hábil" else "$n días hábiles") },
                        onClick = {
                            menu = false
                            // Se pospone desde hoy si ya venció; si no, desde su fecha
                            val nueva = d.calendario.sumarHabiles(if (fecha < d.hoy) d.hoy else fecha, n)
                            avisos.intentar {
                                editarAccion(c, accionId, CambiosAccion(proximaFecha = Campo(nueva)))
                                avisos.avisar("Pospuesta al ${fechaCorta(nueva)}") { editarAccion(c, accionId, CambiosAccion(proximaFecha = Campo(fecha))) }
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Notificación pendiente: marcarla atendida (con deshacer) o registrar la acción que la atiende. */
@Composable
private fun AccionesNotificacion(id: String, d: Datos, anchas: Boolean, alRegistrar: () -> Unit) {
    val c = LocalEstudio.current.c
    val avisos = Avisos(LocalSnackbar.current, rememberCoroutineScope())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = if (anchas) Modifier.fillMaxWidth() else Modifier) {
        BotonContorno(
            "Hecho",
            {
                avisos.intentar {
                    c.notificaciones.actualizar(id, Cambios<Notificacion>().fijar("estado", "atendida").fijar("atendida_en", d.hoy))
                    avisos.avisar("Marcada como atendida") {
                        c.notificaciones.actualizar(id, Cambios<Notificacion>().fijar("estado", "pendiente").fijar("atendida_en", null as LocalDate?))
                    }
                }
            },
            if (anchas) Modifier.weight(1f) else Modifier,
            icono = Iconos.Check,
        )
        BotonContorno("Registrar acción", alRegistrar, if (anchas) Modifier.weight(1f) else Modifier)
    }
}

@Composable
private fun ColumnaLateral(
    d: Datos,
    nuevas: List<Notificacion>,
    audiencias: List<pe.expedita.domain.Audiencia>,
    ultimas: List<pe.expedita.domain.Accion>,
    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
    alRegistrar: (RutaRegistrar) -> Unit,
    alDefinir: (Notificacion) -> Unit,
) {
    val x = ExpeditaTema.colores
    Seccion(
        "Nuevo en el SINOE",
        cantidad = nuevas.size.takeIf { it > 0 },
        accion = { BotonTexto("Ver todas", { alIr(RutaBandeja()) }) },
    ) {
        if (nuevas.isEmpty()) {
            Text("Nada nuevo por revisar.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = x.grafito)
        } else {
            Lista {
                for (n in nuevas) {
                    val exp = n.expedienteId?.let { d.expPorId[it] }
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(n.asunto.ifEmpty { "Notificación" }, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (exp != null) Mono(etiquetaExp(exp), color = x.grafito) else Mono(n.numero, color = x.grafito)
                            Text("· ${fecha(n.recibido)}", style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 1)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (n.vencimiento == null) BotonContorno("Definir plazo", { alDefinir(n) })
                            BotonContorno("Registrar acción", { alRegistrar(RutaRegistrar(notificacionId = n.id)) })
                        }
                    }
                    Separador()
                }
            }
        }
        BotonTexto("Nueva notificación", { alIr(RutaBandeja(nueva = true)) })
    }
    Seccion(
        "Audiencias",
        cantidad = audiencias.size.takeIf { it > 0 },
        accion = { BotonTexto("Ver agenda", { alIr(RutaAgenda()) }) },
    ) {
        if (audiencias.isEmpty()) {
            Text("Sin audiencias programadas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = x.grafito)
        } else {
            Lista {
                for (a in audiencias) {
                    Row(
                        Modifier.fillMaxWidth().clickable { alAbrir(a.expedienteId) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.width(68.dp)) {
                            Text(fechaMuyCorta(a.fecha), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                            Text(a.hora ?: "Sin hora", style = ExpeditaTema.mono.copy(color = x.grafito, fontSize = MaterialTheme.typography.labelSmall.fontSize))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(a.tipo.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${etiquetaExp(d.expPorId[a.expedienteId])} · ${a.modalidad.valor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = x.grafito,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Separador()
                }
            }
        }
    }
    Seccion("Últimas acciones") {
        if (ultimas.isEmpty()) {
            Text("Aún no hay acciones registradas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = x.grafito)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                for (a in ultimas) {
                    Row(Modifier.clickable { alAbrir(a.expedienteId) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(x.sello))
                        Column {
                            Text(a.tipo.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                "${fecha(a.fecha)} · ${a.responsable} · ${etiquetaExp(d.expPorId[a.expedienteId])}",
                                style = MaterialTheme.typography.labelSmall,
                                color = x.grafito,
                            )
                        }
                    }
                }
            }
        }
    }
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
                Text("Siguiente: ${texto.titulo}", style = MaterialTheme.typography.bodyMedium, color = ExpeditaTema.colores.grafito)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonContorno("Continuar", { alNavegar("/primeros-pasos") })
                BotonTexto("Ocultar", { g.ocultar(true) })
            }
        }
    }
}
