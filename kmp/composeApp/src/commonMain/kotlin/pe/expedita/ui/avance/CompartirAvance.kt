package pe.expedita.ui.avance

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonDestructivo
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.domain.Expediente
import pe.expedita.domain.avance.EnlaceCliente
import pe.expedita.domain.avance.enlaceVigente
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.fase2b.Dialogo
import pe.expedita.ui.fase2b.rememberCopiar
import pe.expedita.ui.fecha
import pe.expedita.ui.plataforma.origenApp

private val VIGENCIAS = listOf("30" to "30 días", "90" to "90 días", "180" to "6 meses", "" to "Sin vencimiento")

fun urlAvance(token: String) = "${origenApp()}/avance/$token"

/** Codificación mínima para el texto de `wa.me` (equivale a `encodeURIComponent`). */
private fun codificar(s: String): String {
    val sb = StringBuilder()
    for (b in s.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        val seguro = (c in 'A'.code..'Z'.code) || (c in 'a'.code..'z'.code) || (c in '0'.code..'9'.code) || c.toChar() in "-_.!~*'()"
        if (seguro) sb.append(c.toChar()) else sb.append('%').append(c.toString(16).uppercase().padStart(2, '0'))
    }
    return sb.toString()
}

/**
 * RF-40: crea, copia y revoca enlaces privados para que el cliente vea el avance de su expediente (CompartirAvance.tsx).
 * Es un diálogo: muéstralo cuando [abierto] sea true y ciérralo en [alCerrar] (p. ej. desde el menú «Más» de la ficha).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoCompartirAvance(exp: Expediente, abierto: Boolean, alCerrar: () -> Unit) {
    if (!abierto) return
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val copiar = rememberCopiar()
    val uri = LocalUriHandler.current
    val alcance = rememberCoroutineScope()
    var enlaces by remember { mutableStateOf<List<EnlaceCliente>?>(null) }
    var vigencia by remember { mutableStateOf("90") }
    var ocupado by remember { mutableStateOf(false) }

    suspend fun cargar() {
        enlaces = try {
            estudio.c.enlaces.delExpediente(exp.id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            avisar("No se pudieron cargar los enlaces")
            emptyList()
        }
    }
    LaunchedEffect(exp.id) { cargar() }

    val vigentes = (enlaces ?: emptyList()).filter { enlaceVigente(it, d.hoy) }

    fun copiarEnlace(token: String) {
        copiar(urlAvance(token))
        avisar("Enlace copiado")
    }

    fun crear() {
        ocupado = true
        alcance.launch {
            try {
                val e = estudio.c.enlaces.crear(exp.id, if (vigencia.isNotEmpty()) sumarDias(d.hoy, vigencia.toInt()) else null)
                cargar()
                copiarEnlace(e.token)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                avisar("No se pudo crear el enlace")
            } finally {
                ocupado = false
            }
        }
    }

    fun revocar(id: String) {
        alcance.launch {
            try {
                estudio.c.enlaces.revocar(id)
                cargar()
                avisar("Enlace desactivado. Quien lo tenga ya no podrá abrirlo.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                avisar("No se pudo desactivar")
            }
        }
    }

    fun whatsapp(token: String) =
        "https://wa.me/?text=" + codificar("Hola, aquí puede revisar el avance de su expediente ${exp.numero}: ${urlAvance(token)}")

    Dialogo(
        titulo = "Compartir avance con el cliente",
        descripcion = "El cliente verá la etapa, las fechas y tipos de movimiento y sus próximas audiencias. No verá notas, descripciones, responsables ni documentos.",
        alCerrar = alCerrar,
        botones = { BotonTexto("Cerrar", alCerrar) },
    ) {
        Selector("Vigencia del enlace", vigencia, VIGENCIAS.map { it.first }, { v -> VIGENCIAS.first { it.first == v }.second }, Modifier.fillMaxWidth()) { vigencia = it }
        BotonPrimario(if (ocupado) "Creando…" else "Crear y copiar enlace", ::crear, modifier = Modifier.fillMaxWidth(), habilitado = !ocupado)

        Text(
            "Enlaces activos" + (if (enlaces != null) " (${vigentes.size})" else ""),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when {
            enlaces == null -> Text("Cargando…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            vigentes.isEmpty() -> Text(
                "Todavía no has compartido este expediente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> Column {
                for (e in vigentes) {
                    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "…/avance/${e.token.take(10)}…",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = pe.expedita.ui.tema.ExpeditaTema.mono.fontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                if (e.expira != null) "Vence el ${fecha(e.expira)}" else "Sin vencimiento",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BotonContorno("Copiar", { copiarEnlace(e.token) })
                            BotonContorno("WhatsApp", { uri.openUri(whatsapp(e.token)) })
                            BotonTexto("Ver", { uri.openUri(urlAvance(e.token)) })
                            BotonDestructivo("Desactivar", { revocar(e.id) })
                        }
                    }
                    Separador()
                }
            }
        }
    }
}
