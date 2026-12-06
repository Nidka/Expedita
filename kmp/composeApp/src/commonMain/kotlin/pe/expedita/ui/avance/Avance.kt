package pe.expedita.ui.avance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import pe.expedita.application.Contenedor
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.ModalidadAudiencia
import pe.expedita.domain.avance.AvanceCliente
import pe.expedita.domain.plazos.VIAS
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.fecha
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.fechaMuyCorta

private sealed interface EstadoAvance {
    data object Cargando : EstadoAvance
    data object Error : EstadoAvance
    data class Ok(val a: AvanceCliente) : EstadoAvance
}

private fun modalidad(m: ModalidadAudiencia) = when (m) {
    ModalidadAudiencia.VIRTUAL -> "Virtual"
    ModalidadAudiencia.PRESENCIAL -> "Presencial"
    ModalidadAudiencia.MIXTA -> "Mixta"
}

/**
 * RF-40: pantalla pública (sin sesión) con el avance de un expediente, pensada para abrirse desde WhatsApp.
 * Debe mostrarse ANTES del inicio de sesión cuando la dirección es `/avance/<token>` (Avance.tsx).
 */
@Composable
fun PantallaAvance(c: Contenedor, token: String) {
    var estado by remember(token) { mutableStateOf<EstadoAvance>(EstadoAvance.Cargando) }
    LaunchedEffect(token) {
        estado = try {
            EstadoAvance.Ok(c.enlaces.avance(token))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            EstadoAvance.Error
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 672.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
            AnimatedContent(estado, transitionSpec = { fadeIn(tweenCorto()) togetherWith fadeOut(tweenCorto()) }, label = "avance") { e ->
            when (e) {
                EstadoAvance.Cargando -> Column(Modifier.fillMaxWidth().padding(vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    pe.expedita.ui.tema.SimboloExpedita(Modifier.height(40.dp), color = pe.expedita.ui.tema.ExpeditaTema.colores.grafito)
                    Text("Cargando…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                EstadoAvance.Error -> Column(
                    Modifier.fillMaxWidth().padding(vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    androidx.compose.material3.Icon(pe.expedita.ui.tema.Iconos.Ojo, contentDescription = null, Modifier.size(32.dp), tint = pe.expedita.ui.tema.ExpeditaTema.colores.grafito)
                    Text("Este enlace no está disponible", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
                    Text(
                        "Puede que haya vencido o que el estudio lo haya desactivado. Pida un enlace nuevo a su abogado.",
                        Modifier.widthIn(max = 380.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                is EstadoAvance.Ok -> Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { Contenido(e.a) }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Contenido(a: AvanceCliente) {
    val archivado = a.estado == EstadoExpediente.ARCHIVADO
    val ultimo = a.movimientos.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(a.estudio, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Avance de su expediente", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(a.numero, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontFamily = pe.expedita.ui.tema.ExpeditaTema.mono.fontFamily))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!a.cliente.isNullOrEmpty()) Dato("Cliente", a.cliente!!)
            if (!a.materia.isNullOrEmpty()) Dato("Materia", a.materia!!)
            if (!a.organo.isNullOrEmpty()) Dato("Juzgado", a.organo!!)
            Dato("Estado", if (archivado) "Concluido / archivado" else "En trámite")
            if (ultimo != null) Dato("Último movimiento", fecha(ultimo.fecha))
        }
    }

    TarjetaAvance {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column {
                Text(
                    if (!a.etapa.isNullOrEmpty()) "Etapa actual: ${a.etapa}" else "Etapa del proceso",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(VIAS[a.via]?.nombre ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RutaEtapas(VIAS[a.via]?.etapas ?: emptyList(), a.etapa)
        }
    }

    if (a.audiencias.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Próximas audiencias", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            for (x in a.audiencias) {
                TarjetaAvance {
                    Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.width48(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                fechaMuyCorta(x.fecha).substringAfter(' ').uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(x.fecha.day.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(x.tipo, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            Text(
                                fechaLarga(x.fecha) + (if (!x.hora.isNullOrEmpty()) " · ${x.hora} h" else "") + " · ${modalidad(x.modalidad)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Lo que hemos hecho", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        if (a.movimientos.isNotEmpty()) {
            TarjetaAvance {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                    a.movimientos.forEachIndexed { i, m ->
                        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(
                                Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape)
                                    .background(if (i == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(m.tipo, style = MaterialTheme.typography.bodyMedium)
                                Text(fechaLarga(m.fecha), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        } else {
            TarjetaAvance {
                Text(
                    "Aún no hay movimientos registrados.",
                    Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Separador()
        Text(
            "Información referencial preparada por ${a.estudio}. Para cualquier consulta, comuníquese con su abogado.",
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            if (a.expira != null) "Este enlace es personal y vence el ${fecha(a.expira)}." else "Este enlace es personal; no lo comparta.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Modifier.width48(): Modifier = this.then(Modifier.widthIn(min = 48.dp))

@Composable
private fun Dato(k: String, v: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun TarjetaAvance(contenido: @Composable () -> Unit) {
    val x = pe.expedita.ui.tema.ExpeditaTema.colores
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(x.hoja).border(1.dp, x.linea, MaterialTheme.shapes.large),
    ) { contenido() }
}

/** Ruta procesal como barra segmentada con la etapa actual y la siguiente (RutaEtapas.tsx, vista angosta). */
@Composable
fun RutaEtapas(etapas: List<String>, etapa: String?) {
    val actual = if (etapa != null) etapas.indexOf(etapa) else -1
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            etapas.forEachIndexed { i, _ ->
                Box(
                    Modifier.weight(1f).height(6.dp).clip(CircleShape)
                        .background(if (i <= actual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                (if (actual >= 0) etapas[actual] else "Etapa sin definir") + if (actual >= 0) " · ${actual + 1} de ${etapas.size}" else "",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            if (actual >= 0 && actual < etapas.size - 1) {
                Text("Sigue: ${etapas[actual + 1]}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
