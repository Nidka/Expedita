package pe.expedita.ui.primerospasos

import androidx.compose.ui.Alignment
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import pe.expedita.domain.Rol
import pe.expedita.domain.guia.PasoId
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.Iconos
import pe.expedita.ui.tema.IconosCasos

private class Lamina(val icono: androidx.compose.ui.graphics.vector.ImageVector, val titulo: String, val texto: String, val puntos: List<String> = emptyList())

private fun claveVista(usuario: String) = "expedita:bienvenida:$usuario"

/**
 * Recorrido de bienvenida (Bienvenida.tsx): se abre solo la primera vez que cada persona entra y se puede volver a ver
 * con [abrirRecorrido]. Cuatro láminas cortas sin ilustraciones. Va en el Shell, una sola vez.
 *
 * @param alNavegar recibe «/primeros-pasos» al terminar (administradores)
 */
@Composable
fun DialogoBienvenida(alNavegar: (String) -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val miembro = d.sesion.miembro
    val esAdmin = miembro.rol == Rol.ADMIN
    var abierto by remember { mutableStateOf(leerLocal(claveVista(miembro.userId)) == null) }
    var i by remember { mutableStateOf(0) }

    val solicitudes by recorridoSolicitado.collectAsState()
    LaunchedEffect(solicitudes) {
        if (solicitudes > 0) {
            i = 0
            abierto = true
        }
    }
    if (!abierto) return

    // Máximo tres pasos, saltables en cualquier momento (design-system.md, «Entrada tranquila»).
    val laminas = listOf(
        Lamina(
            IconosCasos.Campana,
            "Hola, ${miembro.nombre.split(' ').first()}. «Hoy» te dice qué hacer",
            "Plazos, notificaciones y expedientes de ${d.sesion.orgNombre} en un solo lugar. La primera pantalla junta lo que vence hoy y esta semana.",
            listOf("Rojo: vencido. Empieza por ahí.", "Ámbar: vence hoy.", "Cada fila te lleva al expediente."),
        ),
        Lamina(
            Iconos.Registrar,
            "Registra cada impulso",
            "Cada escrito, visita o revisión del CEJ se anota en «Registrar acción». Así el expediente deja de figurar sin movimiento.",
            listOf("Las notificaciones calculan solas el vencimiento en días hábiles.", "Busca lo que sea con Ctrl + K."),
        ),
        if (esAdmin) {
            Lamina(pe.expedita.ui.tema.IconosEstudio.Ajustes, "Deja listo el estudio", "La guía de primeros pasos te lleva, uno por uno, a cargar los expedientes, invitar al equipo y conectar el SINOE.")
        } else {
            Lamina(Iconos.Check, "Listo para empezar", "Si algo no está claro, abre la Ayuda desde el menú o pulsa el «?» de cada pantalla.")
        },
    )
    val ultima = i == laminas.size - 1
    val l = laminas[i]

    fun cerrar(destino: String? = null) {
        escribirLocal(claveVista(miembro.userId), "1")
        marcarPaso(miembro.orgId, miembro.userId, PasoId.RECORRIDO)
        abierto = false
        if (destino != null) alNavegar(destino)
    }

    AlertDialog(
        onDismissRequest = { cerrar() },
        icon = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (i == 0) pe.expedita.ui.tema.LogotipoExpedita(tamaño = 28.dp)
                androidx.compose.material3.Icon(l.icono, contentDescription = null, Modifier.size(32.dp), tint = ExpeditaTema.colores.grafito)
            }
        },
        title = { Text(l.titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${i + 1} de ${laminas.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(l.texto, style = MaterialTheme.typography.bodyMedium)
                for (p in l.puntos) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(ExpeditaTema.colores.sello))
                        Text(p, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (j in laminas.indices) {
                        Box(
                            Modifier.height(6.dp).width(if (j == i) 20.dp else 6.dp).clip(CircleShape)
                                .background(if (j == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                !ultima -> BotonPrimario("Siguiente", { i++ })
                esAdmin -> BotonPrimario("Ir a primeros pasos", { cerrar("/primeros-pasos") })
                else -> BotonPrimario("Empezar", { cerrar() })
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (i > 0) BotonTexto("Anterior", { i-- })
                if (!ultima) BotonTexto("Saltar", { cerrar() })
            }
        },
    )
}
