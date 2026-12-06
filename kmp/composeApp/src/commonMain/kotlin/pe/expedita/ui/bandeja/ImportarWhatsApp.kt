package pe.expedita.ui.bandeja

import pe.expedita.ui.componentes.CampoTextoLargo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import pe.expedita.ui.plataforma.seleccionarArchivo
import pe.expedita.ui.plataforma.seleccionarArchivoDisponible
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.AccionPropuestaIA
import pe.expedita.application.ExpedienteRefIA
import pe.expedita.application.MensajeParaIA
import pe.expedita.application.casosuso.RegistrarAccionCmd
import pe.expedita.application.casosuso.registrarAccion
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.TIPOS_ACCION
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.agenda.proponerSeguimiento
import pe.expedita.domain.expediente.normalizarCodigo
import pe.expedita.domain.expediente.parsearNumeroExpediente
import pe.expedita.domain.shared.sumarDias
import pe.expedita.domain.whatsapp.MensajeChat
import pe.expedita.domain.whatsapp.filtrarMensajes
import pe.expedita.domain.whatsapp.leerChat
import pe.expedita.infrastructure.almacenLocalPlataforma
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.CampoFecha
import pe.expedita.ui.componentes.PanelFormulario
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.plural
import pe.expedita.ui.tema.ExpeditaTema

/** Mensajes ya registrados desde este dispositivo, para no duplicarlos si se vuelve a pegar el mismo chat. */
private const val CLAVE_IMPORTADOS = "expedita.whatsapp-importados"
private const val MAX_POR_LOTE = 80

private fun leerImportados(): Set<String> =
    runCatching { almacenLocalPlataforma().leer(CLAVE_IMPORTADOS) }.getOrNull()
        ?.split('\n')?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

private fun guardarImportados(ids: Set<String>) {
    runCatching { almacenLocalPlataforma().escribir(CLAVE_IMPORTADOS, ids.toList().takeLast(2000).joinToString("\n")) }
}

/** Huella estable de un mensaje (no depende del orden en que se exporta el chat). */
private fun huella(m: MensajeChat) = "${m.fecha} ${m.hora} ${m.autor} ${m.texto.take(60).replace('\n', ' ')}"

private class Propuesta(
    val p: AccionPropuestaIA,
    val mensaje: MensajeChat,
    val expediente: Expediente?,
    marcada: Boolean,
) {
    var marcada by mutableStateOf(marcada)
}

private fun buscarExpediente(ref: String?, expedientes: List<Expediente>): Expediente? {
    if (ref.isNullOrEmpty()) return null
    val num = parsearNumeroExpediente(ref)
    if (num != null) return expedientes.firstOrNull { it.numero == num.valor }
    val cod = normalizarCodigo(ref)
    return expedientes.firstOrNull { e -> e.codigo != null && e.codigo!!.split(" / ").any { it == cod } }
}

/** «Importar de WhatsApp»: Claude propone una acción por mensaje del chat exportado y la persona elige cuáles registrar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportarWhatsApp(alCerrar: () -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var texto by remember { mutableStateOf("") }
    var desde by remember { mutableStateOf<LocalDate?>(sumarDias(d.hoy, -7)) }
    var autores by remember { mutableStateOf<Set<String>?>(null) }
    var propuestas by remember { mutableStateOf<List<Propuesta>?>(null) }
    var trabajando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val mensajes = remember(texto) { leerChat(texto) }
    val todosAutores = remember(mensajes) { mensajes.map { it.autor }.distinct().sortedBy { it.lowercase() } }
    val elegidos = autores ?: todosAutores.toSet()
    val importados = remember { leerImportados() }
    val candidatos = filtrarMensajes(mensajes, desde, elegidos.toList()).filter { huella(it) !in importados }

    fun interpretar() {
        if (candidatos.isEmpty()) { error = "No hay mensajes nuevos con esos filtros."; return }
        error = null
        trabajando = true
        scope.launch {
            try {
                val lote = candidatos.takeLast(MAX_POR_LOTE)
                val porId = lote.associateBy { it.id }
                val r = c.ia.interpretarMensajes(
                    lote.map { MensajeParaIA(it.id, it.autor, it.texto, it.fecha.toString()) },
                    d.expedientes.filter { it.estado == EstadoExpediente.ACTIVO }.map { ExpedienteRefIA(it.numero, it.codigo, it.cliente) },
                )
                propuestas = r.filter { it.mensajeId in porId && !it.descripcion.isNullOrEmpty() }.map { p ->
                    val exp = buscarExpediente(p.numero, d.expedientes)
                    Propuesta(p, porId.getValue(p.mensajeId), exp, exp != null && p.duda == null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo interpretar el chat."
            } finally {
                trabajando = false
            }
        }
    }

    fun registrar() {
        val elegidas = propuestas.orEmpty().filter { it.marcada && it.expediente != null }
        if (elegidas.isEmpty()) return
        trabajando = true
        error = null
        scope.launch {
            val hechos = leerImportados().toMutableSet()
            var n = 0
            try {
                for (pr in elegidas) {
                    val p = pr.p
                    val fechaAccion = p.fecha ?: pr.mensaje.fecha
                    val tipo = TIPOS_ACCION.firstOrNull { it.texto == p.tipo } ?: TipoAccion.OTRA
                    val auto = proponerSeguimiento(tipo, fechaAccion, d.calendario)
                    val proximaFecha = p.proximaFecha
                        ?: p.proximaDiasHabiles?.takeIf { it > 0 }?.let { d.calendario.sumarHabiles(fechaAccion, it) }
                        ?: if (!p.proxima.isNullOrEmpty()) null else auto?.proximaFecha
                    registrarAccion(
                        c,
                        RegistrarAccionCmd(
                            expedienteId = pr.expediente!!.id,
                            fecha = fechaAccion,
                            tipo = tipo,
                            descripcion = p.descripcion!!,
                            responsable = pr.mensaje.autor,
                            cargo = p.cargo,
                            proxima = if (proximaFecha != null) (p.proxima ?: auto?.proxima ?: "Revisar si el juzgado proveyó") else p.proxima,
                            proximaFecha = proximaFecha,
                            origen = OrigenAccion.WHATSAPP,
                        ),
                    )
                    hechos.add(huella(pr.mensaje))
                    n++
                }
                avisar(plural(n, "acción registrada desde WhatsApp", "acciones registradas desde WhatsApp"))
                guardarImportados(hechos)
                alCerrar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                guardarImportados(hechos)
                error = "Se registraron $n y luego hubo un error: ${e.message}"
            } finally {
                trabajando = false
            }
        }
    }

    val marcadas = propuestas?.count { it.marcada && it.expediente != null } ?: 0
    val ps = propuestas

    PanelFormulario(
        abierto = true,
        titulo = "Registrar acciones desde WhatsApp",
        alCerrar = { if (!trabajando) alCerrar() },
        guardarTexto = if (ps != null) (if (trabajando) "Registrando…" else "Registrar ${plural(marcadas, "acción", "acciones")}") else (if (trabajando) "Claude está leyendo…" else "Proponer acciones"),
        guardarHabilitado = if (ps != null) !trabajando && marcadas > 0 else !trabajando && candidatos.isNotEmpty(),
        alGuardar = if (ps != null) ::registrar else ::interpretar,
    ) {
        if (ps != null) BotonTexto("Volver a los mensajes", { propuestas = null }, icono = pe.expedita.ui.tema.Iconos.Izquierda)
        else Text(
            "En el grupo del estudio: menú ⋮ → Más → Exportar chat → Sin archivos. Pega aquí el texto o sube el archivo .txt. Claude propone una acción por mensaje y tú eliges cuáles registrar.",
            style = MaterialTheme.typography.bodySmall,
            color = ExpeditaTema.colores.sello,
        )
        if (ps == null) {
            CampoTextoLargo(texto, { texto = it; autores = null }, "Chat exportado", placeholder = "05/11/2026, 14:33 - María: Exp LA-04 presenté pedido de sentencia, cargo 4521-2026", minLineas = 5, maxLineas = 10)
            BotonContorno(
                if (seleccionarArchivoDisponible) "Subir el chat exportado (.txt)" else "Subir archivos aún no está disponible en esta plataforma.",
                {
                    seleccionarArchivo(".txt,text/plain") { _, bytes ->
                        texto = bytes.decodeToString()
                        propuestas = null
                        autores = null
                    }
                },
                habilitado = seleccionarArchivoDisponible,
            )
            if (mensajes.isNotEmpty()) {
                CampoFecha(desde, { desde = it }, "Mensajes desde", Modifier.fillMaxWidth(), maximo = d.hoy)
                Text("Quién los escribió", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (a in todosAutores) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(a in elegidos, { v -> autores = if (v) elegidos + a else elegidos - a })
                            Text(a, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Text(
                    "${plural(candidatos.size, "mensaje nuevo", "mensajes nuevos")} para revisar" +
                        (if (candidatos.size > MAX_POR_LOTE) " (se procesan los últimos $MAX_POR_LOTE)" else "") +
                        ". Los ya registrados desde este dispositivo se omiten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ExpeditaTema.colores.grafito,
                )
            }
        } else if (ps.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Icon(pe.expedita.ui.tema.Iconos.Buscar, contentDescription = null, Modifier.size(32.dp), tint = ExpeditaTema.colores.grafito)
                Text("Claude no encontró acciones de impulso en esos mensajes.", style = MaterialTheme.typography.bodyMedium, color = ExpeditaTema.colores.grafito)
            }
        } else {
            for (pr in ps) {
                val p = pr.p
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ExpeditaTema.colores.hoja).border(1.dp, ExpeditaTema.colores.linea, RoundedCornerShape(12.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(pr.marcada && pr.expediente != null, { pr.marcada = it }, enabled = pr.expediente != null)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${if (pr.expediente != null) etiquetaExp(pr.expediente) else "Expediente no identificado"} · ${p.tipo ?: "Otra"}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        Text(p.descripcion ?: "", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${pr.mensaje.autor} · ${fecha(p.fecha ?: pr.mensaje.fecha)}${p.cargo?.let { " · cargo $it" } ?: ""}${p.proxima?.let { " · próximo: $it" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ExpeditaTema.colores.grafito,
                        )
                        if (p.duda != null || pr.expediente == null) {
                            Text(
                                p.duda ?: "Indica el código o número del expediente en el mensaje y vuelve a intentarlo.",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = ExpeditaTema.colores.advertenciaTexto,
                            )
                        }
                        Text("«${pr.mensaje.texto.take(160)}»", style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic), color = ExpeditaTema.colores.grafito)
                    }
                }
            }
        }
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ExpeditaTema.colores.lacre) }
    }
}
