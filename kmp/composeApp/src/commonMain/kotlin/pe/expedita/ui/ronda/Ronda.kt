package pe.expedita.ui.ronda

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.application.casosuso.RegistrarAccionCmd
import pe.expedita.application.casosuso.registrarAccion
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.agenda.ItemRonda
import pe.expedita.domain.agenda.URL_CEJ
import pe.expedita.domain.agenda.colaRonda
import pe.expedita.domain.expediente.parsearNumeroExpediente
import pe.expedita.domain.shared.compararEs
import pe.expedita.infrastructure.almacenLocalPlataforma
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.RutaRegistrar
import pe.expedita.ui.componentes.Codigo
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Mono
import androidx.compose.animation.animateContentSize
import pe.expedita.ui.expedientes.MasOpciones
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fecha
import pe.expedita.ui.partes
import pe.expedita.ui.plural

private const val CLAVE_RESPONSABLE = "expedita.responsable"

private enum class Resultado { SIN_NOVEDAD, NOVEDAD, SALTADO }

/** Campos del formulario del CEJ, en el orden en que se llenan. */
private fun camposCej(numero: String): List<Pair<String, String>> {
    val n = parsearNumeroExpediente(numero) ?: return emptyList()
    return listOf(
        "Número" to n.numero, "Año" to n.anio, "Incidente" to n.incidente, "Distrito" to n.distrito,
        "Instancia" to n.instancia, "Especialidad" to n.especialidad, "Juzgado" to n.juzgado,
    )
}

private val CADA_DIAS = listOf(1 to "1 día o más", 3 to "3 días o más", 7 to "1 semana o más", 15 to "15 días o más", 30 to "1 mes o más")

/**
 * Ronda de revisión en el CEJ: un expediente a la vez, con el número ya separado en los campos
 * del buscador, y un clic para dejar constancia. El captcha lo resuelve la persona; no se automatiza.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaRonda(alAbrir: (String) -> Unit, alIr: (Any) -> Unit, alRegistrar: (RutaRegistrar) -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val uri = LocalUriHandler.current
    val portapapeles = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var cadaDias by remember { mutableStateOf(7) }
    var carpeta by remember { mutableStateOf("") }
    // La cola se fija al empezar: registrar una revisión no debe reordenar lo que falta.
    var cola by remember { mutableStateOf<List<ItemRonda>?>(null) }
    var indice by remember { mutableStateOf(0) }
    var resultados by remember { mutableStateOf<List<Resultado>>(emptyList()) }
    var novedad by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    val foco = remember { FocusRequester() }

    val carpetas = remember(d.expedientes) {
        d.expedientes.filter { it.estado == EstadoExpediente.ACTIVO && !it.materia.isNullOrEmpty() }.map { it.materia!! }.distinct().sortedWith { a, b -> compararEs(a, b) }
    }
    val candidatos = remember(d.expedientes, d.hoy, cadaDias, carpeta) {
        colaRonda(if (carpeta.isNotEmpty()) d.expedientes.filter { it.materia == carpeta } else d.expedientes, d.hoy, cadaDias)
    }

    val actual = cola?.getOrNull(indice)
    val exp = actual?.let { d.expPorId[it.exp.id] ?: it.exp }
    val ultimaAccion = remember(d.acciones, exp?.id) { exp?.let { e -> d.acciones.filter { it.expedienteId == e.id }.maxByOrNull { it.fecha } } }

    fun copiar(texto: String, aviso: String) {
        portapapeles.setText(AnnotatedString(texto))
        avisar(aviso)
    }

    fun avanzar(r: Resultado) {
        resultados = resultados + r
        novedad = null
        indice += 1
    }

    fun responsable(): String =
        runCatching { almacenLocalPlataforma().leer(CLAVE_RESPONSABLE) }.getOrNull()?.ifEmpty { null } ?: d.sesion.miembro.nombre

    fun registrar(conNovedad: Boolean) {
        val e = exp ?: return
        if (guardando) return
        val texto = if (conNovedad) novedad.orEmpty().trim() else "Revisión en CEJ: sin novedad."
        if (conNovedad && texto.isEmpty()) return
        guardando = true
        scope.launch {
            try {
                registrarAccion(
                    c,
                    RegistrarAccionCmd(
                        expedienteId = e.id,
                        fecha = d.hoy,
                        tipo = TipoAccion.REVISION_EN_CEJ,
                        descripcion = if (conNovedad) "Revisión en CEJ: $texto" else texto,
                        responsable = responsable(),
                        origen = OrigenAccion.CEJ,
                        // Sin novedad no cumple lo pendiente: lo que se esperaba aún no ocurre.
                        cumplirProximas = conNovedad,
                    ),
                )
                avanzar(if (conNovedad) Resultado.NOVEDAD else Resultado.SIN_NOVEDAD)
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                avisar(ex.message ?: "No se pudo guardar.")
            } finally {
                guardando = false
            }
        }
    }

    val encabezado: @Composable () -> Unit = {
        EncabezadoPagina(
            "Ronda de revisión en el CEJ",
            "Un expediente a la vez: abre el CEJ, revisa y deja constancia con un clic. Las revisiones quedan en el historial de cada expediente.",
        )
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                encabezado()
                if (cola == null) {
                    // ---------- Inicio ----------
                    Tarjeta(Modifier.widthIn(max = 680.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            MasOpciones(texto = "Más opciones · ${CADA_DIAS.first { it.first == cadaDias }.second}") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Selector("Revisar los que no se ven hace", cadaDias, CADA_DIAS.map { it.first }, { n -> CADA_DIAS.first { it.first == n }.second }, Modifier.widthIn(min = 240.dp, max = 320.dp)) { cadaDias = it }
                                    Selector("Carpeta", carpeta, listOf("") + carpetas, { it.ifEmpty { "Todas" } }, Modifier.widthIn(min = 240.dp, max = 320.dp)) { carpeta = it }
                                }
                            }
                            if (candidatos.isEmpty()) {
                                Text("Todos los expedientes de esta selección se revisaron en ese periodo.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                val nunca = candidatos.count { it.dias == null }
                                Text(
                                    "${plural(candidatos.size, "expediente", "expedientes")} por revisar" +
                                        (if (nunca > 0) ", $nunca nunca revisados" else "") + ". Primero los que llevan más tiempo sin revisión.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BotonPrimario("Empezar ronda", { cola = candidatos; indice = 0; resultados = emptyList() }, habilitado = candidatos.isNotEmpty())
                            Text(
                                "Atajos: S sin novedad · H hubo novedad · → saltar · C copiar número",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (exp == null) {
                    // ---------- Fin ----------
                    fun n(r: Resultado) = resultados.count { it == r }
                    EstadoVacio(
                        "Ronda terminada",
                        detalle = "${n(Resultado.SIN_NOVEDAD)} sin novedad · ${n(Resultado.NOVEDAD)} con novedad · ${plural(n(Resultado.SALTADO), "saltado", "saltados")}.",
                        accion = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BotonPrimario("Volver a Hoy", { alIr(pe.expedita.ui.RutaHoy) })
                                BotonContorno("Otra ronda", { cola = null })
                            }
                        },
                    )
                } else {
                    // ---------- Expediente actual ----------
                    val lista = cola!!
                    LaunchedEffect(exp.id) { runCatching { foco.requestFocus() } }
                    Column(
                        Modifier.widthIn(max = 760.dp)
                            .focusRequester(foco)
                            .focusable()
                            .onKeyEvent { ev ->
                                if (ev.type != KeyEventType.KeyDown || novedad != null || guardando) return@onKeyEvent false
                                when (ev.key) {
                                    Key.S -> { registrar(false); true }
                                    Key.H -> { novedad = ""; true }
                                    Key.DirectionRight -> { avanzar(Resultado.SALTADO); true }
                                    Key.C -> { copiar(exp.numero, "Número copiado"); true }
                                    else -> false
                                }
                            },
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("${indice + 1} de ${lista.size}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
                                BotonTexto("Terminar aquí", { indice = lista.size })
                            }
                            LinearProgressIndicator(progress = { indice.toFloat() / lista.size }, Modifier.fillMaxWidth())
                        }
                        Tarjeta {
                            Column(Modifier.animateContentSize(tweenCorto()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!exp.codigo.isNullOrEmpty()) Codigo(exp.codigo!!)
                                        Text(partes(exp), Modifier.clickable { alAbrir(exp.id) }, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                                    }
                                    Text(
                                        "${exp.organo ?: "Juzgado sin registrar"} · " +
                                            (actual!!.dias?.let { "última revisión ${fecha(exp.ultimaRevisionCej)} (hace $it días)" } ?: "nunca revisado en el CEJ"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (ultimaAccion != null) {
                                        Text(
                                            "Última acción: ${ultimaAccion.tipo.texto} · ${fecha(ultimaAccion.fecha)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Mono(exp.numero)
                                        BotonContorno("Copiar", { copiar(exp.numero, "Número copiado") })
                                        BotonContorno("Abrir CEJ", { uri.openUri(URL_CEJ) })
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for ((k, v) in camposCej(exp.numero)) {
                                            Column(
                                                Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                                    .clickable { copiar(v, "$k copiado") }.padding(horizontal = 10.dp, vertical = 6.dp),
                                            ) {
                                                Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(v, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                            }
                                        }
                                    }
                                }
                                val nov = novedad
                                if (nov != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pe.expedita.ui.fase2b.CampoTexto(
                                            nov,
                                            { novedad = it },
                                            "¿Qué novedad hay?",
                                            lineas = 3,
                                            maxLineas = 8,
                                            marcador = "Ej.: Resolución N.° 8 que programa audiencia de juzgamiento, pendiente de notificar.",
                                        )
                                        Text(
                                            "Se guarda como revisión en el CEJ y cumple las próximas acciones abiertas. Si hay que hacer algo más, usa «Registrar acción completa».",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                HorizontalDivider()
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (nov == null) {
                                        BotonPrimario("Sin novedad", { registrar(false) }, habilitado = !guardando)
                                        BotonContorno("Hubo novedad", { novedad = "" })
                                    } else {
                                        BotonPrimario(if (guardando) "Guardando…" else "Guardar y seguir", { registrar(true) }, habilitado = !guardando && nov.isNotBlank())
                                        BotonContorno("Registrar acción completa", { alRegistrar(RutaRegistrar(expedienteId = exp.id, tipo = TipoAccion.REVISION_EN_CEJ.texto)) })
                                    }
                                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                        BotonTexto("Saltar →", { avanzar(Resultado.SALTADO) })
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
