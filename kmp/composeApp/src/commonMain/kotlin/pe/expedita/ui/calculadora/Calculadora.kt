package pe.expedita.ui.calculadora

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import pe.expedita.domain.plazos.ActoPlazo
import pe.expedita.domain.plazos.PlazoBasico
import pe.expedita.domain.plazos.UnidadPlazo
import pe.expedita.domain.plazos.VIAS
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.plazos.actosDeVia
import pe.expedita.domain.plazos.aPlazoBasico
import pe.expedita.domain.plazos.calcularVencimiento
import pe.expedita.domain.shared.diaSemana
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.CampoFecha
import pe.expedita.ui.componentes.CasillaTexto
import pe.expedita.ui.componentes.EncabezadoPagina
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.expedientes.MasOpciones
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.componentes.Vence
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.tema.ExpeditaTema

private const val OTRO = "__otro"

private class DiaSaltado(val fecha: LocalDate, val motivo: String)

/** Calculadora de plazos: el mismo cómputo que usan las notificaciones, a mano y con el detalle a la vista. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaCalculadora(alRegistrarNotificacion: () -> Unit) {
    val d by LocalEstudio.current.datos.collectAsState()
    val avisar = LocalAvisar.current
    val portapapeles = LocalClipboardManager.current

    var via by remember { mutableStateOf(ViaId.LAB_ORD) }
    val actos = actosDeVia(via)
    var actoId by remember { mutableStateOf(actos.firstOrNull()?.id ?: OTRO) }
    var diasTexto by remember { mutableStateOf("5") }
    var unidad by remember { mutableStateOf(UnidadPlazo.HABILES) }
    var notificada by remember { mutableStateOf<LocalDate?>(d.hoy) }
    var casilla by remember { mutableStateOf(true) }

    val acto: ActoPlazo? = actos.firstOrNull { it.id == actoId }
    val dias = (diasTexto.toIntOrNull() ?: 1).coerceIn(1, 365)
    val plazo: PlazoBasico = acto?.aPlazoBasico() ?: PlazoBasico(dias, unidad, "plazo indicado")
    val r = notificada?.let { calcularVencimiento(d.calendario, it, plazo, casilla) }

    /** Días no hábiles que el cómputo saltó, con su motivo (feriados y días inhábiles del estudio). */
    val saltados = remember(r, d.calendario) {
        val out = ArrayList<DiaSaltado>()
        if (r != null) {
            var f = sumarDias(r.notificacion, 1)
            while (f <= r.vencimiento && out.size < 40) {
                val motivo = d.calendario.motivoInhabil(f)
                val finde = diaSemana(f) == 0 || diaSemana(f) == 6
                if (motivo != null && !finde) out.add(DiaSaltado(f, motivo))
                f = sumarDias(f, 1)
            }
        }
        out
    }
    fun unidadTexto(u: UnidadPlazo) = if (u == UnidadPlazo.NATURALES) "días naturales" else "días hábiles"

    val texto = if (r == null) "" else
        "${acto?.let { "${it.nombre}: " } ?: ""}vence el ${fechaLarga(r.vencimiento)}. Notificada el ${fechaLarga(r.notificacion)}" +
            (if (casilla) " por casilla; surte efecto el ${fechaLarga(r.efecto)} (CPC art. 155-C)" else "") +
            ". Plazo: ${r.dias} ${unidadTexto(r.unidad)} (${r.norma})." +
            (if (saltados.isNotEmpty()) " No se computan: ${saltados.joinToString("; ") { "${fechaLarga(it.fecha)} (${it.motivo})" }}." else "")

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                EncabezadoPagina(
                    "Calculadora de plazos",
                    "En días hábiles, con feriados nacionales, días inhábiles del estudio y el efecto de la casilla electrónica.",
                    ayuda = "plazos",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Tarjeta(Modifier.widthIn(min = 300.dp, max = 520.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Selector(
                                "Vía procesal", via, VIAS.values.map { it.id }, { VIAS[it]?.nombre ?: it.id }, Modifier.fillMaxWidth(),
                            ) { v ->
                                via = v
                                actoId = actosDeVia(v).firstOrNull()?.id ?: OTRO
                            }
                            Selector(
                                "Acto", actoId, actos.map { it.id } + OTRO,
                                { id -> if (id == OTRO) "Otro plazo (lo indico yo)" else actos.firstOrNull { it.id == id }?.nombre ?: id },
                                Modifier.fillMaxWidth(),
                            ) { actoId = it }
                            if (acto != null) {
                                Text(
                                    "${acto.dias} ${unidadTexto(acto.unidad)} · ${acto.norma}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    pe.expedita.ui.fase2b.CampoTexto(
                                        diasTexto,
                                        { diasTexto = it.filter(Char::isDigit).take(3) },
                                        "Días",
                                        Modifier.weight(1f),
                                        teclado = KeyboardType.Number,
                                        mono = true,
                                    )
                                    Selector(
                                        "Se cuentan", unidad, listOf(UnidadPlazo.HABILES, UnidadPlazo.NATURALES),
                                        { if (it == UnidadPlazo.HABILES) "Hábiles" else "Naturales" }, Modifier.weight(1f),
                                    ) { unidad = it }
                                }
                            }
                            CampoFecha(notificada, { notificada = it }, "Fecha de notificación", Modifier.fillMaxWidth())
                            MasOpciones(inicialAbierto = !casilla) {
                                CasillaTexto(casilla, { casilla = it }, "Notificada por casilla electrónica (surte efecto al 2.º día hábil)")
                            }
                        }
                    }
                    Column(Modifier.widthIn(min = 300.dp, max = 520.dp).animateContentSize(tweenCorto()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        if (r == null) {
                            Text("Indica la fecha de notificación.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Vence el", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                AnimatedContent(r.vencimiento, transitionSpec = { fadeIn(tweenCorto()) togetherWith fadeOut(tweenCorto()) }, label = "vence") { v ->
                                    Text(fechaLarga(v), style = MaterialTheme.typography.headlineMedium)
                                }
                                Vence(r.vencimiento, d.hoy, d.calendario.habilesEntre(d.hoy, r.vencimiento))
                            }
                            val pasos = listOf("Notificación" to r.notificacion) + (if (casilla) listOf("Surte efecto" to r.efecto) else emptyList()) + listOf("Vencimiento" to r.vencimiento)
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                pasos.forEachIndexed { i, (t, f) ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(
                                            Modifier.padding(top = 5.dp).size(11.dp).clip(CircleShape)
                                                .background(if (i == pasos.lastIndex) MaterialTheme.colorScheme.primary else ExpeditaTema.colores.sello),
                                        )
                                        Column {
                                            Text(t, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                            Text(fechaLarga(f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            Text(
                                "Plazo de ${r.dias} ${unidadTexto(r.unidad)} (${r.norma})" +
                                    if (casilla) ", contado desde que surte efecto la notificación en casilla (CPC art. 155-C)." else ", contado desde la notificación.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (saltados.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Días no computados (además de fines de semana)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    for (s in saltados) {
                                        Text("${fechaLarga(s.fecha)} · ${s.motivo}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BotonPrimario("Copiar cómputo", { portapapeles.setText(AnnotatedString(texto)); avisar("Cómputo copiado") })
                                BotonTexto("Registrar notificación", alRegistrarNotificacion)
                            }
                        }
                    }
                }
            }
        }
    }
}
