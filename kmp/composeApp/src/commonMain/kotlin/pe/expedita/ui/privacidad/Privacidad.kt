package pe.expedita.ui.privacidad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Separador

private val SECCIONES = listOf(
    "Quién trata los datos" to listOf(
        "El responsable del banco de datos es el estudio jurídico que usa Expedita para gestionar sus procesos judiciales. Expedita es la herramienta con la que el estudio registra expedientes, plazos, audiencias y acciones de impulso procesal.",
    ),
    "Qué datos se tratan y para qué" to listOf(
        "Datos de identificación y de los procesos judiciales de los clientes y contrapartes (nombres, número de expediente, juzgado, montos y actuaciones), y los datos de acceso de los miembros del estudio (nombre y correo).",
        "Se usan solo para la defensa y el seguimiento de los procesos encargados al estudio. No se venden ni se usan con fines publicitarios.",
    ),
    "Dónde se guardan" to listOf(
        "En una base de datos cifrada en tránsito, aislada por estudio: cada estudio solo puede ver sus propios registros. Se hace un respaldo cifrado cada noche. Las contraseñas del SINOE, del CEJ y del correo del estudio nunca se guardan en Expedita.",
    ),
    "Asistente de inteligencia artificial" to listOf(
        "Cuando un abogado usa el asistente (analizar una notificación, sugerir un impulso o redactar un borrador), los datos del expediente necesarios para esa tarea se envían al proveedor del modelo de IA para procesarlos. Todo lo que propone el asistente es un borrador que revisa un abogado.",
    ),
    "Tus derechos" to listOf(
        "Puedes ejercer tus derechos de acceso, rectificación, cancelación y oposición (ARCO) dirigiéndote al estudio jurídico que gestiona tu caso.",
    ),
)

/**
 * Aviso de privacidad (Ley 29733, Ley de Protección de Datos Personales del Perú). Pantalla pública, sin sesión.
 * TEXTO BASE: el estudio debe revisarlo y completarlo con su razón social, RUC, domicilio y el registro del banco de datos.
 */
@Composable
fun PantallaPrivacidad() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)) {
            Row(Modifier.padding(bottom = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Michi(Pose.SENTADO, Modifier.size(32.dp))
                Text("Expedita", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Text("Aviso de privacidad", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(
                "Ley N.º 29733, Ley de Protección de Datos Personales, y su reglamento.",
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.padding(top = 40.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                for ((titulo, parrafos) in SECCIONES) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(titulo, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        for (p in parrafos) Text(p, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Column(Modifier.padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Separador()
                Text(
                    "Texto base pendiente de revisión por el estudio: completar razón social, RUC, domicilio y el código de inscripción del banco de datos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
