package pe.expedita.ui.asistente

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.application.PeticionEscrito
import pe.expedita.application.ResumenExpedienteIA
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Id
import pe.expedita.domain.TIPOS_ESCRITO
import pe.expedita.domain.agenda.calcularPendientes
import pe.expedita.domain.agenda.estadoMovimiento
import pe.expedita.domain.plazos.VIAS
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.EncabezadoPagina
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import pe.expedita.ui.expedientes.MasOpciones
import pe.expedita.ui.fase2b.Pestanas
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fase2b.CampoTexto
import pe.expedita.ui.fase2b.SelectorExpedienteCampo
import pe.expedita.ui.fase2b.rememberCopiar

@Composable
private fun Resultado(texto: String, etiqueta: String, expId: Id?, alLlevarAEscritos: ((String, Id?) -> Unit)?) {
    val avisar = LocalAvisar.current
    val copiar = rememberCopiar()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${etiqueta.uppercase()} · BORRADOR PARA REVISAR",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (etiqueta == "Escrito" && alLlevarAEscritos != null) BotonTexto("Llevar a Escritos", { alLlevarAEscritos(texto, expId) })
            BotonTexto("Copiar", { copiar(texto); avisar("Copiado") })
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(texto, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = pe.expedita.ui.tema.ExpeditaTema.serif))
            }
        }
    }
}

@Composable
private fun Trabajando(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Sugerencias() {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var texto by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    fun pedir() {
        cargando = true
        alcance.launch {
            try {
                val ctx = d.contexto
                val pendientes = calcularPendientes(d.snapshot, ctx).pendientes
                val resumenes = d.expedientes.filter { it.estado == EstadoExpediente.ACTIVO }.map { e ->
                    val acciones = d.acciones.filter { it.expedienteId == e.id }.sortedByDescending { it.fecha }
                    val prox = acciones.firstOrNull { it.proximaFecha != null && !it.proximaCumplida }
                    ResumenExpedienteIA(
                        id = e.id,
                        etiqueta = etiquetaExp(e),
                        via = VIAS[e.via]?.nombre ?: e.via.id,
                        etapa = e.etapa,
                        diasSinMovimiento = estadoMovimiento(e, d.ultimaAccion, ctx)?.dias,
                        proximoPlazo = prox?.let { "${it.proxima} (${it.proximaFecha})" },
                        alertas = pendientes.filter { it.expedienteId == e.id }.map { "${it.titulo}: ${it.detalle}" },
                        ultimasAcciones = acciones.take(6).map { "${it.fecha} ${it.tipo.texto}: ${it.descripcion}" },
                    )
                }
                texto = estudio.c.ia.sugerirImpulsos(resumenes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo pedir sugerencias.")
            } finally {
                cargando = false
            }
        }
    }

    Tarjeta(Modifier.animateContentSize(tweenCorto())) {
        Text("Sugerencias de impulso", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        Text(
            "Claude revisa etapa, plazos y días sin movimiento de cada expediente activo y propone qué hacer primero.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BotonPrimario(if (cargando) "Revisando expedientes…" else "Pedir sugerencias", ::pedir, habilitado = !cargando)
        if (cargando) Trabajando("Revisando etapas, plazos y días sin movimiento…")
        else if (texto.isNotEmpty()) Resultado(texto, "Sugerencias", null, null)
    }
}

@Composable
private fun Redactar(alLlevarAEscritos: ((String, Id?) -> Unit)?) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var expId by remember { mutableStateOf<Id?>(null) }
    var tipo by remember { mutableStateOf(TIPOS_ESCRITO[0]) }
    var indicaciones by remember { mutableStateOf("") }
    var texto by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    fun redactar() {
        val exp = expId?.let { d.expPorId[it] } ?: return avisar("Elige un expediente.")
        cargando = true
        alcance.launch {
            try {
                texto = estudio.c.ia.redactarEscrito(PeticionEscrito(exp, tipo, indicaciones))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo redactar el borrador.")
            } finally {
                cargando = false
            }
        }
    }

    Tarjeta(Modifier.animateContentSize(tweenCorto())) {
        Text("Redactar escrito", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        Text(
            "Borrador con formato peruano. Los datos que falten quedan entre [CORCHETES].",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SelectorExpedienteCampo(d, expId, { expId = it?.id })
        Selector("Tipo de escrito", tipo, TIPOS_ESCRITO, { it }, Modifier.fillMaxWidth()) { tipo = it }
        MasOpciones(texto = "Más opciones · indicaciones", inicialAbierto = indicaciones.isNotEmpty()) {
            CampoTexto(indicaciones, { indicaciones = it }, "Indicaciones (opcional)", lineas = 2, maxLineas = 5, ayuda = "Ej.: mencionar que la audiencia se frustró dos veces.")
        }
        BotonPrimario(if (cargando) "Redactando…" else "Redactar borrador", ::redactar, habilitado = !cargando)
        if (cargando) Trabajando("Redactando el borrador…")
        else if (texto.isNotEmpty()) Resultado(texto, "Escrito", expId, alLlevarAEscritos)
    }
}

/**
 * Asistente de IA (Asistente.tsx): sugerencias de impulso y borradores de escritos. Nada se presenta ni se guarda solo.
 *
 * @param alLlevarAEscritos abre Escritos con el borrador y el expediente (equivale a `navigate('/escritos', { state })`)
 */
@Composable
fun PantallaAsistente(alLlevarAEscritos: ((texto: String, expedienteId: Id?) -> Unit)? = null) {
    // Una sola tarea a la vez, para que haya una sola acción principal a la vista.
    var tarea by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                EncabezadoPagina(
                    "Asistente",
                    "Claude propone; un abogado revisa y decide. Nada se presenta ni se guarda solo.",
                    ayuda = "asistente",
                )
                Pestanas(listOf(0, 1), tarea, { if (it == 0) "Redactar escrito" else "Sugerencias de impulso" }, { tarea = it })
                AnimatedContent(tarea, transitionSpec = { fadeIn(tweenCorto()) togetherWith fadeOut(tweenCorto()) }, label = "tarea") { t ->
                    if (t == 0) Redactar(alLlevarAEscritos) else Sugerencias()
                }
            }
        }
    }
}
