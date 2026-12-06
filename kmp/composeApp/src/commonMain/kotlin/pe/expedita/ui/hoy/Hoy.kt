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
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.PlantillaTablero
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.delay
import pe.expedita.ui.componentes.BotonIcono
import pe.expedita.ui.componentes.FilasFantasma
import pe.expedita.ui.componentes.altoControl
import pe.expedita.ui.tema.CascadaEntrada
import pe.expedita.ui.tema.EntradaEscalonada
import pe.expedita.ui.tema.anilloFoco
import pe.expedita.ui.tema.entradaPliegue
import pe.expedita.ui.tema.rememberPrefBooleana
import pe.expedita.ui.tema.salidaPliegue
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.tema.reducirMovimiento
import pe.expedita.ui.componentes.AnilloProgreso
import pe.expedita.ui.componentes.BandaOndas
import pe.expedita.ui.componentes.IntensidadOndas
import pe.expedita.ui.tema.SuperficieTinta
import pe.expedita.ui.tema.fondoBandaTinta
import pe.expedita.ui.componentes.CheckAnimado
import pe.expedita.ui.componentes.ConEsqueleto
import pe.expedita.ui.componentes.ConTooltip
import pe.expedita.ui.componentes.EsqueletoHoy
import pe.expedita.ui.componentes.PuntoNuevo
import pe.expedita.ui.componentes.TodoAlDia
import pe.expedita.ui.componentes.TuSemana
import pe.expedita.ui.tema.guardarPrefLocal
import pe.expedita.ui.tema.leerPrefLocal
import pe.expedita.domain.shared.diaSemana
import pe.expedita.domain.shared.sumarDias
import pe.expedita.application.casosuso.previsualizarPlazo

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

/** Máximos de lo que Hoy muestra a la vez (design-system.md, «Entrada tranquila»). */
private const val MAX_AHORA = 3
private const val MAX_SEMANA = 5
private const val MAX_SINOE = 2

/** «Hoy»: qué toca hoy, con los pendientes calculados por el dominio (agenda/QueTocaHoy). */
@Composable
fun PantallaHoy(alAbrir: (String) -> Unit, alIr: (Any) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()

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
    val proximaAudiencia = remember(d.audiencias, d.hoy) {
        d.audiencias.filter { it.estado == EstadoAudiencia.PROGRAMADA && it.fecha >= d.hoy }
            .minWithOrNull(compareBy({ it.fecha }, { it.hora ?: "" }))
    }
    val nuevas = remember(d.notificaciones) {
        d.notificaciones
            .filter { it.estado == EstadoNotificacion.PENDIENTE && (it.origen == OrigenNotificacion.GMAIL || it.vencimiento == null) }
            .sortedByDescending { it.creadoEn }
    }
    val porRevisar = remember(d.expedientes, d.hoy) { colaRonda(d.expedientes, d.hoy, 7).size }
    var definiendo by remember { mutableStateOf<Notificacion?>(null) }

    val nombre = d.sesion.miembro.nombre.substringBefore(' ')
    val titulo = if (nombre.isBlank()) "${saludo()}." else "${saludo()}, $nombre."

    // La cascada de entrada solo se ve la primera vez que se abre Hoy en la sesión.
    val animar = remember { !CascadaEntrada.hoyMostrada }
    LaunchedEffect(Unit) {
        delay(600)
        CascadaEntrada.hoyMostrada = true
    }

    // Avance del día: lo atendido hoy (notificaciones marcadas hoy) frente a lo que sigue pendiente ahora.
    val hechosHoy = remember(d.notificaciones, d.hoy) { d.notificaciones.count { it.estado == EstadoNotificacion.ATENDIDA && it.atendidaEn == d.hoy } }
    val totalHoy = hechosHoy + ahora.size
    var racha by remember { mutableStateOf(0) }
    val hayVencidos = vencidos.isNotEmpty()
    LaunchedEffect(d.cargando, hayVencidos, d.hoy) { if (!d.cargando) racha = actualizarRacha(d.hoy, hayVencidos) }
    // «Tu semana»: solo los lunes, se descarta una vez por lunes.
    val semanaDescartada = rememberPrefBooleana("expedita.hoy.semana.${d.hoy}")
    val mostrarSemana = diaSemana(d.hoy) == 1 && !semanaDescartada.value

    ConEsqueleto(d.cargando, { EsqueletoHoy() }) {
    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            PlantillaTablero(
                encabezado = {
                    EntradaEscalonada(0, animar) {
                      BandaOndas(
                        ExpeditaTema.colores.fondoBandaTinta,
                        Modifier.fillMaxWidth().padding(top = if (pe.expedita.ui.esCompacto()) 0.dp else 16.dp),
                        forma = MaterialTheme.shapes.large,
                      ) {
                      SuperficieTinta {
                      Box(Modifier.heightIn(min = if (pe.expedita.ui.esCompacto()) 0.dp else 208.dp).padding(horizontal = if (pe.expedita.ui.esCompacto()) 20.dp else 32.dp, vertical = if (pe.expedita.ui.esCompacto()) 20.dp else 28.dp), contentAlignment = Alignment.CenterStart) {
                        val textoResumen = resumen(d.cargando, vencidos.size, ahora.size - vencidos.size, proximos.size + seguimiento.size)
                        val indicadores: @Composable () -> Unit = {
                            textoRacha(racha)?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito) }
                            if (totalHoy > 0) AnilloProgreso(hechosHoy, totalHoy, 44.dp, "Tu día")
                        }
                        if (pe.expedita.ui.esCompacto()) {
                            EncabezadoPagina(
                                titulo,
                                textoResumen,
                                acciones = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        indicadores()
                                        ConTooltip("Registrar acción", "R") { BotonPrimario("Registrar acción", { alRegistrar(RutaRegistrar()) }, icono = Iconos.Registrar) }
                                    }
                                },
                                ayuda = "hoy",
                                fecha = fechaLarga(d.hoy),
                            )
                        } else {
                            // En pantallas anchas todo va a la izquierda, sobre el velo liso: las ondas quedan libres a la derecha
                            // y no tapan ningún texto ni botón.
                            val navegar = LocalNavegar.current
                            Column(Modifier.widthIn(max = 600.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(fechaLarga(d.hoy), style = MaterialTheme.typography.bodyMedium, color = ExpeditaTema.colores.grafito)
                                Text(titulo, style = MaterialTheme.typography.headlineMedium, maxLines = 2)
                                Text(textoResumen, style = MaterialTheme.typography.bodyLarge, color = ExpeditaTema.colores.grafito)
                                Row(
                                    Modifier.padding(top = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ConTooltip("Registrar acción", "R") { BotonPrimario("Registrar acción", { alRegistrar(RutaRegistrar()) }, icono = Iconos.Registrar) }
                                    pe.expedita.ui.ayuda.BotonAyuda("hoy", navegar)
                                    indicadores()
                                }
                            }
                        }
                      }
                      }
                      }
                    }
                },
                captura = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        EntradaEscalonada(1, animar) { CapturaRapida({ alRegistrar(RutaRegistrar()) }) }
                        EntradaEscalonada(2, animar) { EmpiezaAqui(alNavegar = LocalNavegar.current) }
                        if (mostrarSemana) TuSemana(d, sumarDias(d.hoy, -1), alDescartar = { semanaDescartada.value = true })
                    }
                },
                principal = { EntradaEscalonada(3, animar) { Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { ColumnaPrincipal(d, ahora, proximos, alAbrir, alIr, alRegistrar) } } },
                contexto = { EntradaEscalonada(4, animar) { Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { ColumnaLateral(d, nuevas.take(MAX_SINOE), nuevas.size, proximaAudiencia, alAbrir, alIr, alRegistrar) { definiendo = it } } } },
                pie = {
                    EntradaEscalonada(5, animar) {
                        MasDeTuDia(d, resultado.indicadores, porRevisar, seguimiento, ultimas, alAbrir, alIr)
                    }
                },
            )
        }
    }
    }
    definiendo?.let { DefinirPlazo(it, alCerrar = { definiendo = null }) }
}

/**
 * «Más de tu día»: lo que no es urgente (cifras, seguimiento, últimas acciones). Cerrado por defecto; la persona decide
 * abrirlo y la app recuerda su elección.
 */
@Composable
private fun MasDeTuDia(
    d: Datos,
    i: pe.expedita.domain.agenda.Indicadores,
    porRevisar: Int,
    seguimiento: List<Pendiente>,
    ultimas: List<pe.expedita.domain.Accion>,
    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
) {
    if (d.cargando) return
    val x = ExpeditaTema.colores
    val abierto = rememberPrefBooleana("expedita.hoy.mas", false)
    val giro by animateFloatAsState(if (abierto.value) 180f else 0f, tweenCorto(), label = "giro")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = altoControl()).clip(MaterialTheme.shapes.small)
                .anilloFoco(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClickLabel = if (abierto.value) "Plegar Más de tu día" else "Abrir Más de tu día") { abierto.value = !abierto.value }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Más de tu día", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(Iconos.Abajo, contentDescription = null, tint = x.grafito, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = giro })
        }
        Separador()
        AnimatedVisibility(abierto.value, enter = entradaPliegue(), exit = salidaPliegue()) {
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Resumen(i.notificacionesPendientes, i.plazosVencidos, i.plazosPorVencer, i.sinMovimiento, porRevisar, alIr)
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
                Seccion("Últimas acciones") {
                    if (ultimas.isEmpty()) {
                        Text("Aún no hay acciones registradas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = x.grafito)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                            for (a in ultimas) {
                                Row(
                                    Modifier.anilloFoco(MaterialTheme.shapes.small).clickable { alAbrir(a.expedienteId) },
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(x.sello))
                                    Column {
                                        Text(a.tipo.texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                        Text(
                                            "${fecha(a.fecha)} · ${a.responsable} · ${etiquetaExp(d.expPorId[a.expedienteId])}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = x.grafito,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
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
    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
    alRegistrar: (RutaRegistrar) -> Unit,
) {
    val x = ExpeditaTema.colores
    if (d.cargando) {
        FilasFantasma(3)
        return
    }
    var verTodosAhora by remember { mutableStateOf(false) }
    if (ahora.isNotEmpty()) {
        val visibles = if (verTodosAhora) ahora else ahora.take(MAX_AHORA)
        Seccion("Atender ahora", cantidad = ahora.size) {
            ListaPlazos { for (p in visibles) FilaPendiente(p, d, alAbrir, alIr, alRegistrar) }
            if (ahora.size > MAX_AHORA) {
                BotonTexto(if (verTodosAhora) "Ver menos" else "Ver los ${ahora.size}", { verTodosAhora = !verTodosAhora })
            }
        }
    } else {
        // Nada urgente: un estado sereno, sin confeti.
        TodoAlDia()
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
        if (proximos.isNotEmpty()) ListaPlazos { for (p in proximos.take(MAX_SEMANA)) FilaPendiente(p, d, alAbrir, alIr, alRegistrar) }
        if (proximos.size > MAX_SEMANA) {
            BotonTexto("Ver los ${proximos.size} en la agenda", { alIr(RutaAgenda()) })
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
    val c = LocalEstudio.current.c
    val avisos = Avisos(LocalSnackbar.current, rememberCoroutineScope())
    // Al marcar «Hecho» el check se dibuja (280 ms) en el lugar de los botones y, un instante después, se guarda y la fila se va.
    var hecho by remember { mutableStateOf(false) }
    // Tras el check, la fila se pliega (200 ms) y recién entonces se guarda, para que no desaparezca de golpe.
    var plegada by remember { mutableStateOf(false) }
    val menuPosponer = remember { mutableStateOf(false) }
    val id = p.clave.drop(2)
    val marcarHecho: (() -> Unit)? = when {
        p.tipo == TipoPendiente.PROXIMA && p.fecha != null -> {
            {
                avisos.intentar {
                    hecho = true
                    delay(320)
                    plegada = true
                    delay(220)
                    try {
                        editarAccion(c, id, CambiosAccion(proximaCumplida = true))
                    } catch (e: Exception) { plegada = false; hecho = false; throw e }
                    avisos.avisar("Marcada como hecha") { editarAccion(c, id, CambiosAccion(proximaCumplida = false)) }
                }
            }
        }
        p.tipo == TipoPendiente.NOTIFICACION -> {
            {
                avisos.intentar {
                    hecho = true
                    delay(320)
                    plegada = true
                    delay(220)
                    try {
                        c.notificaciones.actualizar(id, Cambios<Notificacion>().fijar("estado", "atendida").fijar("atendida_en", d.hoy))
                    } catch (e: Exception) { plegada = false; hecho = false; throw e }
                    avisos.avisar("Marcada como atendida") {
                        c.notificaciones.actualizar(id, Cambios<Notificacion>().fijar("estado", "pendiente").fijar("atendida_en", null as LocalDate?))
                    }
                }
            }
        }
        else -> null
    }
    val puedePosponer = p.tipo == TipoPendiente.PROXIMA && p.fecha != null
    PlegableAlHecho(!plegada) {
    FilaPlazo(
        tipo = tipo,
        textoEstado = texto,
        titulo = p.titulo,
        expediente = exp?.let { etiquetaExp(it) },
        juzgado = if (exp != null || !conPlazo) (if (exp != null) tipoTexto(p.tipo) else "${tipoTexto(p.tipo)} · ${p.detalle}") else p.detalle,
        alPulsar = abrir,
        alHecho = marcarHecho?.takeIf { !hecho },
        alPosponer = if (puedePosponer && !hecho) ({ menuPosponer.value = true }) else null,
        acciones = {
            val anchas = esCompacto()
            when {
                hecho -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CheckAnimado(true, tamaño = 24.dp)
                    Text("Hecho", style = MaterialTheme.typography.labelLarge, color = ExpeditaTema.colores.musgo)
                }
                p.tipo == TipoPendiente.PROXIMA && p.fecha != null -> AccionesProxima(id, p.fecha!!, d, anchas, marcarHecho!!, menuPosponer, avisos)
                p.tipo == TipoPendiente.NOTIFICACION -> AccionesNotificacion(anchas, marcarHecho!!) { alRegistrar(RutaRegistrar(notificacionId = id)) }
                else -> BotonContorno("Abrir", abrir, if (anchas) Modifier.fillMaxWidth() else Modifier)
            }
        },
    )
    }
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

/** Hecho y posponer para una próxima acción, sin abrir formularios. Con tooltips «Hecho · H» y «Posponer · P». */
@Composable
private fun AccionesProxima(accionId: String, fecha: LocalDate, d: Datos, anchas: Boolean, alHecho: () -> Unit, menu: androidx.compose.runtime.MutableState<Boolean>, avisos: Avisos) {
    val c = LocalEstudio.current.c
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = if (anchas) Modifier.fillMaxWidth() else Modifier) {
        ConTooltip("Hecho", "H", if (anchas) Modifier.weight(1f) else Modifier) {
            BotonContorno("Hecho", alHecho, if (anchas) Modifier.fillMaxWidth() else Modifier, icono = Iconos.Check)
        }
        ConTooltip("Posponer", "P", if (anchas) Modifier.weight(1f) else Modifier) {
            Box {
                BotonContorno("Posponer", { menu.value = true }, if (anchas) Modifier.fillMaxWidth() else Modifier)
                DropdownMenu(menu.value, { menu.value = false }) {
                    for (n in listOf(1, 3, 5, 10)) {
                        DropdownMenuItem(
                            text = { Text(if (n == 1) "1 día hábil" else "$n días hábiles") },
                            onClick = {
                                menu.value = false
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
}

/** Notificación pendiente: marcarla atendida (con deshacer) o registrar la acción que la atiende. */
@Composable
private fun AccionesNotificacion(anchas: Boolean, alHecho: () -> Unit, alRegistrar: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = if (anchas) Modifier.fillMaxWidth() else Modifier) {
        ConTooltip("Hecho", "H", if (anchas) Modifier.weight(1f) else Modifier) {
            BotonContorno("Hecho", alHecho, if (anchas) Modifier.fillMaxWidth() else Modifier, icono = Iconos.Check)
        }
        BotonContorno("Registrar acción", alRegistrar, if (anchas) Modifier.weight(1f) else Modifier)
    }
}

@Composable
private fun ColumnaLateral(
    d: Datos,
    nuevas: List<Notificacion>,
    totalNuevas: Int,
    proxima: pe.expedita.domain.Audiencia?,

    alAbrir: (String) -> Unit,
    alIr: (Any) -> Unit,
    alRegistrar: (RutaRegistrar) -> Unit,
    alDefinir: (Notificacion) -> Unit,
) {
    val x = ExpeditaTema.colores
    Seccion(
        "Nuevo en el SINOE",
        cantidad = totalNuevas.takeIf { it > 0 },
        accion = { BotonTexto(if (totalNuevas > nuevas.size) "Ver los $totalNuevas" else "Ver todas", { alIr(RutaBandeja()) }) },
    ) {
        if (nuevas.isEmpty()) {
            Text("Nada nuevo por revisar.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = x.grafito)
        } else {
            Lista {
                for (n in nuevas) {
                    val exp = n.expedienteId?.let { d.expPorId[it] }
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            // «Nuevo»: llegó en los últimos 2 días
                            if (n.recibido >= sumarDias(d.hoy, -2)) PuntoNuevo()
                            Text(n.asunto.ifEmpty { "Notificación" }, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (exp != null) Mono(etiquetaExp(exp), color = x.grafito) else Mono(n.numero, color = x.grafito)
                            Text("· ${fecha(n.recibido)}", style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 1)
                        }
                        if (n.vencimiento == null) SugerenciaPlazo(n, d) { alDefinir(n) }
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
        "Próxima audiencia",
        
        accion = { BotonTexto("Ver agenda", { alIr(RutaAgenda()) }) },
    ) {
        if (proxima == null) {
            Text("Sin audiencias programadas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = x.grafito)
        } else {
            Lista {
                for (a in listOf(proxima)) {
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
}

/**
 * «Empieza aquí»: lista de pasos con barra de progreso. Cada paso lleva directo a hacerlo; al completarse se dibuja su check
 * y, cuando todo está listo, la tarjeta se va sola con un fundido. Se puede descartar con la X (se recuerda en el dispositivo).
 */
@Composable
private fun EmpiezaAqui(alNavegar: (String) -> Unit) {
    val g = rememberGuia()
    val x = ExpeditaTema.colores
    // Al terminar todo se deja ver el último check (900 ms) y la tarjeta se desvanece.
    var visible by remember { mutableStateOf(!(g.completo || g.oculta)) }
    LaunchedEffect(g.completo, g.oculta) {
        if (g.oculta) visible = false
        else if (g.completo) { delay(900); visible = false }
        else visible = true
    }
    AnimatedVisibility(visible, enter = fadeIn(tweenCorto()), exit = fadeOut(tweenCorto())) {
        Column(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(x.hoja).border(1.dp, x.linea, MaterialTheme.shapes.large)
                .padding(start = 16.dp, top = 8.dp, bottom = 12.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Empieza aquí · ${g.hechos} de ${g.total}", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                BotonTexto("Ver todos", { alNavegar("/primeros-pasos") })
                BotonIcono(Iconos.Cerrar, "Descartar «Empieza aquí»", { g.ocultar(true) })
            }
            Box(Modifier.padding(end = 12.dp)) { BarraProgreso(g.hechos, g.total) }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Solo lo que falta (hasta 3): lo hecho ya no ocupa lugar; queda resumido en la barra y el contador.
                val pendientes = g.pasos.filter { !it.hecho }.take(3)
                for (paso in pendientes) {
                    val t = TEXTO_PASO[paso.id.id] ?: continue
                    val ir: () -> Unit = { if (t.accion.a == "#recorrido") pe.expedita.ui.primerospasos.abrirRecorrido() else alNavegar(t.accion.a) }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = altoControl()).clip(MaterialTheme.shapes.small).anilloFoco(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button, onClickLabel = t.titulo, onClick = ir)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(20.dp).clip(CircleShape).border(1.5.dp, if (paso.hecho) x.musgo else x.bordeControl, CircleShape), contentAlignment = Alignment.Center) {
                            if (paso.hecho) CheckAnimado(true, tamaño = 16.dp)
                        }
                        Text(
                            t.titulo,
                            Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (paso.hecho) x.grafito else x.textoCuerpo,
                            textDecoration = if (paso.hecho) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(Iconos.Derecha, null, Modifier.size(16.dp), tint = x.grafito)
                    }
                }
            }
        }
    }
}

/**
 * Días seguidos sin plazos vencidos («12 días al día»). No hay historial de vencimientos en los datos, así que se lleva un
 * contador local (clave `expedita.hoy.racha` = «fecha|días»): cada día que se abre Hoy sin vencidos suma uno si el día
 * anterior también cumplía; con vencidos vuelve a 0 sin mensaje. Solo cuenta los días en que se abrió la app.
 */
private fun actualizarRacha(hoy: LocalDate, hayVencidos: Boolean): Int {
    val clave = "expedita.hoy.racha"
    val (ultima, n) = leerPrefLocal(clave)?.split('|')?.let { p ->
        runCatching { LocalDate.parse(p[0]) to p[1].toInt() }.getOrNull()
    } ?: (null to 0)
    val nuevo = when {
        hayVencidos -> 0
        ultima == hoy -> n
        ultima != null && sumarDias(ultima, 1) == hoy -> n + 1
        else -> 1
    }
    if (ultima != hoy || nuevo != n) guardarPrefLocal(clave, "$hoy|$nuevo")
    return nuevo
}

/** Texto de la racha: discreto, con un hito sutil cada 7 días. */
private fun textoRacha(n: Int): String? = when {
    n < 2 -> null
    n % 7 == 0 -> "$n días al día · ${if (n == 7) "una semana" else "${n / 7} semanas"}"
    else -> "$n días al día"
}

/**
 * Sugerencia en línea para una notificación sin plazo: «Sugerido: 5 días hábiles · vence vie 11 · Definir».
 * Usa el mismo cálculo del dominio ([previsualizarPlazo]) cuando la notificación ya tiene tipo de acto; si no, solo invita a definirlo.
 * Se descarta con la X y no vuelve (se recuerda en el dispositivo por notificación).
 */
@Composable
private fun SugerenciaPlazo(n: Notificacion, d: Datos, alDefinir: () -> Unit) {
    val descartada = rememberPrefBooleana("expedita.sugerencia.${n.id}")
    if (descartada.value) return
    val x = ExpeditaTema.colores
    val computo = remember(n.id, n.actoId, n.recibido, n.casilla) { previsualizarPlazo(d.calendario, n.recibido, n.casilla, n.actoId) }
    val texto = if (computo != null) {
        val unidad = if (computo.unidad == pe.expedita.domain.plazos.UnidadPlazo.HABILES) plural(computo.dias, "día hábil", "días hábiles") else plural(computo.dias, "día", "días")
        "Sugerido: $unidad · vence ${fechaCorta(computo.vencimiento)}"
    } else {
        "Sin plazo todavía"
    }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.primaryContainer).padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = x.textoCuerpo, maxLines = 2)
        BotonTexto("Definir", alDefinir)
        BotonIcono(Iconos.Cerrar, "Descartar la sugerencia", { descartada.value = true })
    }
}

/** Pliega la fila (shrink + fundido, 200 ms) al marcar «Hecho»; con movimiento reducido, solo fundido. */
@Composable
private fun PlegableAlHecho(visible: Boolean, contenido: @Composable () -> Unit) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        exit = if (reducirMovimiento()) fadeOut(tweenCorto()) else androidx.compose.animation.shrinkVertically(tweenCorto()) + fadeOut(tweenCorto()),
    ) { contenido() }
}
