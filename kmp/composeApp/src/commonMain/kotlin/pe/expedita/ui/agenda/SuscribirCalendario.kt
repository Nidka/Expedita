package pe.expedita.ui.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.application.Cambios
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.Rol
import pe.expedita.domain.guia.PasoId
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.DialogoForm
import pe.expedita.ui.plataforma.origenApp
import pe.expedita.ui.primerospasos.marcarPaso
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Clave nueva de 256 bits en hexadecimal (64 caracteres), de dos UUID v4 generados con el generador seguro de la plataforma. */
@OptIn(ExperimentalUuidApi::class)
private fun claveNueva(): String =
    (Uuid.random().toByteArray() + Uuid.random().toByteArray()).joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

private val PASOS: List<Pair<String, List<String>>> = listOf(
    "Google Calendar (computadora)" to listOf(
        "Abre calendar.google.com.",
        "A la izquierda, junto a «Otros calendarios», pulsa «+» → «Desde URL».",
        "Pega la dirección y pulsa «Añadir calendario».",
        "Aparecerá en tu celular si usas la app de Google Calendar con la misma cuenta.",
    ),
    "iPhone" to listOf("Ajustes → Calendario → Cuentas → Añadir cuenta → Otra.", "«Añadir calendario suscrito» y pega la dirección."),
    "Outlook" to listOf("Calendario → Agregar calendario → Suscribirse desde la web.", "Pega la dirección y ponle un nombre."),
)

/** RF-30: plazos, audiencias y próximas acciones en el calendario de cada abogado, sin conectar cuentas. */
@Composable
fun SuscribirCalendario(alCerrar: () -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val portapapeles = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var cambiando by remember { mutableStateOf(false) }
    var confirmando by remember { mutableStateOf(false) }
    val token = d.config.tokenCalendario
    val origen = origenApp()
    val url = if (token.isNullOrEmpty()) "" else "$origen/calendario/$token.ics"
    val miembro = d.sesion.miembro

    fun cambiar() {
        cambiando = true
        scope.launch {
            try {
                estudio.c.config.guardar(Cambios<ConfigOrg>().fijar("token_calendario", claveNueva()))
                estudio.recargar("config")
                avisar("Dirección nueva creada. Compártela con el equipo para que vuelvan a suscribirse.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                avisar("No se pudo cambiar")
            } finally {
                cambiando = false
            }
        }
    }

    DialogoForm(
        "Ver la agenda en tu calendario",
        alCerrar,
        "Plazos, audiencias y próximas acciones del estudio en Google Calendar, el iPhone u Outlook. Se actualiza solo, cada pocas horas (lo decide cada calendario).",
        pie = { TextButton(alCerrar) { Text("Cerrar") } },
    ) {
        if (url.isEmpty()) {
            Text(
                "Disponible cuando el estudio está conectado a la base de datos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    url, {}, Modifier.weight(1f),
                    readOnly = true, singleLine = true,
                    label = { Text("Dirección del calendario") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                )
                Button({
                    portapapeles.setText(AnnotatedString(url))
                    marcarPaso(miembro.orgId, miembro.userId, PasoId.CALENDARIO)
                    avisar("Dirección copiada. Ahora pégala en tu calendario; los pasos están aquí abajo.")
                }) { Text("Copiar") }
            }
            Text(
                "Es privada: quien la tenga verá los plazos y audiencias con los nombres de los clientes. No la publiques.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for ((titulo, pasos) in PASOS) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(titulo, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    pasos.forEachIndexed { i, p ->
                        Text("${i + 1}. $p", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (miembro.rol == Rol.ADMIN) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "¿Se filtró la dirección o salió alguien del equipo?",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton({ confirmando = true }, enabled = !cambiando) {
                        Text(if (cambiando) "Cambiando…" else "Cambiar dirección", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("Cambiar dirección") },
            text = { Text("La dirección actual dejará de funcionar en todos los calendarios donde se agregó. ¿Continuar?") },
            confirmButton = { TextButton({ confirmando = false; cambiar() }) { Text("Continuar") } },
            dismissButton = { TextButton({ confirmando = false }) { Text("Cancelar") } },
        )
    }
}
