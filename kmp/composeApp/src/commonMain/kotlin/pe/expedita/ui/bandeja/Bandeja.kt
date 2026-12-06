package pe.expedita.ui.bandeja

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.Cambios
import pe.expedita.application.casosuso.RegistrarNotificacionCmd
import pe.expedita.application.casosuso.previsualizarPlazo
import pe.expedita.application.casosuso.registrarNotificacion
import pe.expedita.application.ActoRef
import pe.expedita.ui.plataforma.seleccionarArchivo
import pe.expedita.ui.plataforma.seleccionarArchivoDisponible
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Notificacion
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.expediente.parsearNumeroExpediente
import pe.expedita.domain.notificaciones.extraerDeCorreo
import pe.expedita.domain.plazos.ACTOS
import pe.expedita.domain.plazos.ActoPlazo
import pe.expedita.domain.plazos.ObligadoPlazo
import pe.expedita.domain.plazos.UnidadPlazo
import pe.expedita.domain.plazos.VIAS
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.plazos.actosDeVia
import pe.expedita.domain.plazos.fechaEfecto
import pe.expedita.domain.plazos.viaPorEspecialidad
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalSnackbar
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.RutaRegistrar
import pe.expedita.ui.componentes.CampoFecha
import pe.expedita.ui.componentes.CasillaTexto
import pe.expedita.ui.componentes.DialogoForm
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.componentes.Vence
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.tema.ExpeditaTema

/** Texto de un acto del catálogo para los selectores: «Contestar demanda — 10 hábiles (juzgado)». */
fun textoActo(a: ActoPlazo): String =
    "${a.nombre} — ${a.dias} ${if (a.unidad == UnidadPlazo.NATURALES) "naturales" else "hábiles"}" +
        if (a.obligado != ObligadoPlazo.PARTE) " (${a.obligado.valor})" else ""

private fun actosPara(numero: String, existenteVia: ViaId?): List<ActoPlazo> {
    val num = parsearNumeroExpediente(numero)
    val via = existenteVia ?: if (num != null) viaPorEspecialidad(num.especialidad) else ViaId.OTRA
    return actosDeVia(via)
}

/** Notificaciones (Bandeja.tsx): pendientes y atendidas, con el plazo calculado en días hábiles. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaBandeja(abrirNueva: Boolean, alAbrir: (String) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val sinoe = LocalSinoe.current
    val snackbar = LocalSnackbar.current
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var pestana by remember { mutableStateOf(0) }
    var nueva by remember(abrirNueva) { mutableStateOf(abrirNueva) }
    var definiendo by remember { mutableStateOf<Notificacion?>(null) }
    val ordenadas = remember(d.notificaciones) { d.notificaciones.sortedBy { it.vencimiento?.toString() ?: "9999" } }
    val pendientes = d.notificaciones.count { it.estado == EstadoNotificacion.PENDIENTE }

    fun cambiarEstado(id: String, atendida: Boolean) {
        scope.launch {
            try {
                c.notificaciones.actualizar(
                    id,
                    Cambios<Notificacion>()
                        .fijar("estado", if (atendida) "atendida" else "pendiente")
                        .fijar("atendida_en", if (atendida) d.hoy else null as LocalDate?),
                )
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar.")
            }
        }
    }

    fun marcarAtendida(id: String) {
        scope.launch {
            try {
                c.notificaciones.actualizar(id, Cambios<Notificacion>().fijar("estado", "atendida").fijar("atendida_en", d.hoy))
                val r = snackbar.showSnackbar("Marcada como atendida", actionLabel = "Deshacer", duration = SnackbarDuration.Long)
                if (r == SnackbarResult.ActionPerformed) {
                    runCatching {
                        c.notificaciones.actualizar(id, Cambios<Notificacion>().fijar("estado", "pendiente").fijar("atendida_en", null as LocalDate?))
                    }
                }
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar.")
            }
        }
    }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Pagina {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                    EncabezadoPagina(
                        "Notificaciones",
                        "Avisos del SINOE y de los juzgados, con el plazo calculado en días hábiles.",
                        acciones = { Button({ nueva = true }) { Text("Nueva notificación") } },
                        ayuda = "notificaciones",
                    )
                    if (sinoe != null && sinoe.configurado) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val u = sinoe.ultima
                            Text(
                                "Correo del SINOE: " + if (sinoe.revisando) "revisando…" else if (u != null) "revisado a las ${sinoe.horaLima(u)}" else "pendiente de revisar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            sinoe.error?.let { Text("· $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                            TextButton({ scope.launch { sinoe.revisar(true) } }, enabled = !sinoe.revisando) { Text("Revisar ahora") }
                        }
                    }
                    PrimaryTabRow(pestana, containerColor = MaterialTheme.colorScheme.background) {
                        Tab(pestana == 0, { pestana = 0 }, text = { Text("Pendientes · $pendientes") })
                        Tab(pestana == 1, { pestana = 1 }, text = { Text("Atendidas") })
                    }
                    val estado = if (pestana == 0) EstadoNotificacion.PENDIENTE else EstadoNotificacion.ATENDIDA
                    val items = ordenadas.filter { it.estado == estado }
                    if (items.isEmpty()) {
                        if (estado == EstadoNotificacion.PENDIENTE) {
                            EstadoVacio(
                                "No hay notificaciones pendientes",
                                Pose.LIBROS,
                                texto = "Cuando llegue un aviso del SINOE, pégalo aquí y calculamos el plazo.",
                                accion = { OutlinedButton({ nueva = true }) { Text("Registrar una notificación") } },
                            )
                        } else {
                            EstadoVacio("Aún no hay notificaciones atendidas")
                        }
                    } else {
                        Lista {
                            for (n in items) {
                                FilaNotificacion(
                                    n, d, estado,
                                    alAbrir = alAbrir,
                                    alDefinir = { definiendo = n },
                                    alRegistrar = { alRegistrar(RutaRegistrar(notificacionId = n.id)) },
                                    alAtendida = { marcarAtendida(n.id) },
                                    alReabrir = { cambiarEstado(n.id, false) },
                                )
                                Separador()
                            }
                        }
                    }
                }
            }
        }
    }

    if (nueva) NuevaNotificacion(alCerrar = { nueva = false })
    definiendo?.let { DefinirPlazo(it, alCerrar = { definiendo = null }) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaNotificacion(
    n: Notificacion,
    d: pe.expedita.ui.Datos,
    estado: EstadoNotificacion,
    alAbrir: (String) -> Unit,
    alDefinir: () -> Unit,
    alRegistrar: () -> Unit,
    alAtendida: () -> Unit,
    alReabrir: () -> Unit,
) {
    val amplio = LocalAnchoAmplio.current
    val restantes = n.vencimiento?.let { d.calendario.habilesEntre(d.hoy, it) }
    val exp = n.expedienteId?.let { d.expPorId[it] }
    val sev = when {
        estado == EstadoNotificacion.ATENDIDA -> Severidad.INFO
        restantes == null -> Severidad.PROXIMO
        restantes < 0 -> Severidad.VENCIDO
        restantes <= 3 -> Severidad.URGENTE
        else -> Severidad.PROXIMO
    }
    val color = when (sev) {
        Severidad.VENCIDO -> MaterialTheme.colorScheme.error
        Severidad.URGENTE -> ExpeditaTema.colores.advertencia
        Severidad.PROXIMO -> MaterialTheme.colorScheme.primary
        Severidad.INFO -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    val vence: @Composable () -> Unit = {
        val v = n.vencimiento
        if (estado == EstadoNotificacion.PENDIENTE && v != null && restantes != null) Vence(v, d.hoy, restantes)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 7.dp).size(8.dp).clip(CircleShape).background(color))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!amplio && n.vencimiento != null) vence()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(n.asunto, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                if (n.origen == pe.expedita.domain.OrigenNotificacion.GMAIL) {
                    Text(
                        "SINOE",
                        Modifier.clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 6.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (exp != null) {
                    Text(
                        etiquetaExp(exp),
                        Modifier.clickable { alAbrir(exp.id) },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Mono(n.numero)
                }
                Text(
                    " · notificada ${fecha(n.recibido)}${if (n.casilla) " por casilla" else ""}" +
                        if (estado == EstadoNotificacion.ATENDIDA && n.atendidaEn != null) " · atendida ${fecha(n.atendidaEn)}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!n.resumen.isNullOrEmpty()) Text(n.resumen!!, Modifier.widthIn(max = 640.dp).padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (estado == EstadoNotificacion.PENDIENTE) {
                    if (n.vencimiento == null) OutlinedButton(alDefinir) { Text("Definir plazo") }
                    Button(alRegistrar) { Text("Registrar acción") }
                    OutlinedButton(alAtendida) { Text("Atendida") }
                } else {
                    TextButton(alReabrir) { Text("Reabrir") }
                }
            }
        }
        if (amplio && n.vencimiento != null) vence()
    }
}

// ---------- Nueva notificación ----------

@Composable
fun NuevaNotificacion(alCerrar: () -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var texto by remember { mutableStateOf("") }
    var numero by remember { mutableStateOf("") }
    var asunto by remember { mutableStateOf("") }
    var recibido by remember { mutableStateOf<LocalDate?>(d.hoy) }
    var casilla by remember { mutableStateOf(true) }
    var actoId by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf<LocalDate?>(null) }
    var resumen by remember { mutableStateOf("") }
    var analizando by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    val num = parsearNumeroExpediente(numero)
    val existente = num?.let { n -> d.expedientes.firstOrNull { it.numero == n.valor } }
    val via = existente?.via ?: if (num != null) viaPorEspecialidad(num.especialidad) else ViaId.OTRA
    val actos = actosDeVia(via)
    val computo = recibido?.let { previsualizarPlazo(d.calendario, it, casilla, actoId.ifEmpty { null }) }

    fun extraer() {
        val r = extraerDeCorreo(texto)
        r.numero?.let { numero = it }
        r.asunto?.let { asunto = it }
        r.recibido?.let { recibido = it }
        casilla = r.casilla
        avisar(if (r.numero != null) "Datos extraídos. Revísalos." else "No se encontró un número de expediente en el texto.")
    }

    fun analizar() {
        if (texto.isBlank()) return avisar("Pega primero el texto del correo.")
        analizando = true
        scope.launch {
            try {
                val base = extraerDeCorreo(texto)
                val numIA = base.numero?.let { parsearNumeroExpediente(it) }
                val viaIA = if (numIA != null) (d.expedientes.firstOrNull { it.numero == numIA.valor }?.via ?: viaPorEspecialidad(numIA.especialidad)) else via
                val r = c.ia.analizarNotificacion(texto, actosDeVia(viaIA).map { ActoRef(it.id, it.nombre) })
                r.numero?.let { numero = it }
                r.asunto?.let { asunto = it }
                r.recibido?.let { recibido = it }
                if (r.actoId != null && actosDeVia(viaIA).any { it.id == r.actoId }) actoId = r.actoId!!
                r.plazoFijado?.let { manual = it }
                r.resumen?.let { resumen = it }
                casilla = base.casilla
                avisar("Claude propuso los datos. Revisa el plazo antes de guardar.")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo analizar el texto.")
            } finally {
                analizando = false
            }
        }
    }

    /** RF-35: Claude lee el PDF de la resolución (se envía en base64 al mismo backend que en la web) y propone los datos. */
    fun analizarPdf(nombre: String, bytes: ByteArray) {
        if (!nombre.lowercase().endsWith(".pdf")) return avisar("Elige un archivo PDF.")
        if (bytes.size > 8 * 1024 * 1024) return avisar("El PDF pesa más de 8 MB. Sube solo la resolución, no el expediente completo.")
        analizando = true
        scope.launch {
            try {
                val pdf = kotlin.io.encoding.Base64.encode(bytes)
                val r = c.ia.analizarResolucion(pdf, ACTOS.map { ActoRef(it.id, "${it.nombre} (${VIAS[it.via]?.nombre})") })
                val numIA = r.numero?.let { parsearNumeroExpediente(it) }
                val viaIA = if (numIA != null) (d.expedientes.firstOrNull { it.numero == numIA.valor }?.via ?: viaPorEspecialidad(numIA.especialidad)) else via
                r.numero?.let { numero = it }
                r.asunto?.let { asunto = it }
                r.recibido?.let { recibido = it }
                if (r.actoId != null && actosDeVia(viaIA).any { it.id == r.actoId }) actoId = r.actoId!!
                r.plazoFijado?.let { manual = it }
                r.resumen?.let { resumen = it }
                if (texto.isBlank()) texto = "Resolución en PDF: $nombre"
                avisar("Claude leyó la resolución. Revisa los datos y el plazo antes de guardar.")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo leer el PDF.")
            } finally {
                analizando = false
            }
        }
    }

    fun guardar() {
        if (num == null) return avisar("El número de expediente no es válido.")
        val f = recibido ?: return avisar("Elige la fecha de notificación.")
        guardando = true
        scope.launch {
            try {
                val r = registrarNotificacion(
                    c,
                    RegistrarNotificacionCmd(
                        numero = numero,
                        asunto = asunto,
                        recibido = f,
                        casilla = casilla,
                        actoId = actoId.ifEmpty { null },
                        vencimientoManual = manual,
                        resumen = resumen.ifEmpty { null },
                        texto = texto.ifEmpty { null },
                    ),
                )
                avisar(if (r.expedienteCreado != null) "Notificación guardada y expediente creado" else "Notificación guardada")
                alCerrar()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar.")
            } finally {
                guardando = false
            }
        }
    }

    DialogoForm(
        "Nueva notificación",
        alCerrar,
        "Pega el correo del SINOE o del juzgado. Nada se guarda hasta que lo confirmes.",
        pie = {
            TextButton(alCerrar) { Text("Cancelar") }
            Button(::guardar, enabled = !guardando && num != null && asunto.isNotBlank()) { Text(if (guardando) "Guardando…" else "Guardar notificación") }
        },
    ) {
        OutlinedTextField(texto, { texto = it }, Modifier.fillMaxWidth(), label = { Text("Texto del correo (opcional)") }, minLines = 4, maxLines = 8)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(::extraer) { Text("Extraer datos") }
            OutlinedButton(::analizar, enabled = !analizando) { Text(if (analizando) "Analizando…" else "Analizar con Claude") }
            OutlinedButton({ seleccionarArchivo(".pdf,application/pdf", ::analizarPdf) }, enabled = !analizando && seleccionarArchivoDisponible) { Text("Leer PDF de la resolución") }
        }
        OutlinedTextField(
            numero, { numero = it }, Modifier.fillMaxWidth(),
            label = { Text("N.° de expediente") },
            supportingText = {
                Text(
                    if (num != null) (if (existente != null) "Existe: ${etiquetaExp(existente)}" else "Nuevo · vía ${VIAS[via]?.nombre}")
                    else "Formato 00000-0000-0-0000-XX-XX-00",
                )
            },
            singleLine = true,
        )
        CampoFecha(recibido, { recibido = it }, "Fecha de notificación", Modifier.fillMaxWidth(), maximo = d.hoy)
        OutlinedTextField(asunto, { asunto = it }, Modifier.fillMaxWidth(), label = { Text("Asunto") }, singleLine = true)
        CasillaTexto(casilla, { casilla = it }, "Notificada por casilla electrónica (surte efecto al 2.º día hábil)")
        Selector("Acto a cumplir", actoId, listOf("") + actos.map { it.id }, { id -> if (id.isEmpty()) "Sin plazo del catálogo" else actos.firstOrNull { it.id == id }?.let(::textoActo) ?: id }, Modifier.fillMaxWidth()) { actoId = it }
        if (computo != null) {
            Text(
                computo.detalle,
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        CampoFecha(manual, { manual = it }, "Vencimiento fijado por la resolución", Modifier.fillMaxWidth(), ayuda = "Solo si la resolución fija un plazo propio; reemplaza al cálculo.", opcional = true)
        OutlinedTextField(resumen, { resumen = it }, Modifier.fillMaxWidth(), label = { Text("Resumen (opcional)") }, minLines = 2)
    }
}

// ---------- Definir plazo ----------

@Composable
fun DefinirPlazo(notificacion: Notificacion, alCerrar: () -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    val exp = notificacion.expedienteId?.let { d.expPorId[it] }
    val actos = actosPara(notificacion.numero, exp?.via)
    var actoId by remember { mutableStateOf(notificacion.actoId ?: "") }
    var casilla by remember { mutableStateOf(notificacion.casilla) }
    var manual by remember { mutableStateOf<LocalDate?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var verTexto by remember { mutableStateOf(false) }
    val computo = previsualizarPlazo(d.calendario, notificacion.recibido, casilla, actoId.ifEmpty { null })

    fun guardar() {
        guardando = true
        scope.launch {
            try {
                val venc = manual ?: computo?.vencimiento
                c.notificaciones.actualizar(
                    notificacion.id,
                    Cambios<Notificacion>()
                        .fijar("acto_id", actoId.ifEmpty { null })
                        .fijar("casilla", casilla)
                        .fijar("efecto", computo?.efecto ?: fechaEfecto(d.calendario, notificacion.recibido, casilla))
                        .fijar("vencimiento", venc),
                )
                avisar(if (venc != null) "Plazo definido. Vence el $venc" else "Plazo definido")
                alCerrar()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar.")
            } finally {
                guardando = false
            }
        }
    }

    DialogoForm(
        "Definir plazo",
        alCerrar,
        "${notificacion.asunto} · notificada el ${notificacion.recibido}",
        pie = {
            TextButton(alCerrar) { Text("Cancelar") }
            Button(::guardar, enabled = !guardando && (actoId.isNotEmpty() || manual != null)) { Text(if (guardando) "Guardando…" else "Guardar plazo") }
        },
    ) {
        Selector("Acto a cumplir", actoId, listOf("") + actos.map { it.id }, { id -> if (id.isEmpty()) "Sin plazo del catálogo" else actos.firstOrNull { it.id == id }?.let { a -> "${a.nombre} — ${a.dias} ${if (a.unidad == UnidadPlazo.NATURALES) "naturales" else "hábiles"}" } ?: id }, Modifier.fillMaxWidth()) { actoId = it }
        CasillaTexto(casilla, { casilla = it }, "Notificada por casilla electrónica (surte efecto al 2.º día hábil)")
        if (computo != null) Text(computo.detalle, style = MaterialTheme.typography.bodyMedium)
        CampoFecha(manual, { manual = it }, "Vencimiento fijado por la resolución", Modifier.fillMaxWidth(), ayuda = "Solo si la resolución fija un plazo propio; reemplaza al cálculo.", opcional = true)
        if (!notificacion.texto.isNullOrEmpty()) {
            TextButton({ verTexto = !verTexto }) { Text(if (verTexto) "Ocultar el texto del aviso" else "Ver el texto del aviso") }
            if (verTexto) {
                Text(
                    notificacion.texto!!,
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
