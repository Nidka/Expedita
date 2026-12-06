package pe.expedita.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.EstadoVisita
import pe.expedita.domain.shared.diaSemana
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.Datos
import pe.expedita.ui.tema.ExpeditaTema

private val NOMBRES = listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

private class DiaSemana(val fecha: LocalDate) {
    var plazos = 0
    var vencidos = 0
    var audiencias = 0
    var visitas = 0
}

private fun plural(n: Int, uno: String) = "$n $uno${if (n > 1) "s" else ""}"

/** Próximos 7 días desde hoy con lo que vence o se programa cada día (Semana.tsx). */
@Composable
fun Semana(d: Datos, alPulsar: () -> Unit, modifier: Modifier = Modifier, barras: Boolean = false) {
    val dias = remember(d.hoy, d.notificaciones, d.acciones, d.audiencias, d.visitas) {
        val base = List(7) { DiaSemana(sumarDias(d.hoy, it)) }
        val porFecha = base.associateBy { it.fecha }
        for (n in d.notificaciones) {
            val v = n.vencimiento
            val x = if (n.estado == EstadoNotificacion.PENDIENTE && v != null) porFecha[v] else null
            if (x != null) { if (v!! < d.hoy) x.vencidos++ else x.plazos++ }
        }
        for (a in d.acciones) {
            val f = a.proximaFecha
            val x = if (f != null && !a.proximaCumplida) porFecha[f] else null
            if (x != null) { if (f!! < d.hoy) x.vencidos++ else x.plazos++ }
        }
        for (a in d.audiencias) if (a.estado == EstadoAudiencia.PROGRAMADA) porFecha[a.fecha]?.let { it.audiencias++ }
        for (v in d.visitas) if (v.estado == EstadoVisita.PROGRAMADA) porFecha[v.fecha]?.let { it.visitas++ }
        base
    }
    val x = ExpeditaTema.colores
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (dia in dias) {
            val hoy = dia.fecha == d.hoy
            val inhabil = !d.calendario.esHabil(dia.fecha)
            val motivo = d.calendario.motivoInhabil(dia.fecha)
            val descripcion = listOfNotNull(
                dia.vencidos.takeIf { it > 0 }?.let { plural(it, "vencido") },
                dia.plazos.takeIf { it > 0 }?.let { plural(it, "plazo") },
                dia.audiencias.takeIf { it > 0 }?.let { plural(it, "audiencia") },
                dia.visitas.takeIf { it > 0 }?.let { plural(it, "visita") },
            ).joinToString(", ")
            val etiqueta = "${NOMBRES[diaSemana(dia.fecha)]} ${dia.fecha.day}${if (hoy) ", hoy" else ""}${motivo?.let { ", $it" } ?: ""}: ${descripcion.ifEmpty { "sin eventos" }}"
            val tenue = x.grafito.copy(alpha = 0.55f)
            Column(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (hoy) x.hoja else Color.Transparent)
                    .then(if (hoy) Modifier.border(1.dp, x.linea, RoundedCornerShape(10.dp)) else Modifier)
                    .clickable(role = Role.Button, onClick = alPulsar)
                    .semantics { contentDescription = etiqueta }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(if (hoy) "Hoy" else NOMBRES[diaSemana(dia.fecha)], style = MaterialTheme.typography.labelMedium, color = if (inhabil) tenue else x.grafito)
                Box(Modifier.size(36.dp).clip(CircleShape).background(if (hoy) MaterialTheme.colorScheme.primary else Color.Transparent), contentAlignment = Alignment.Center) {
                    Text(
                        dia.fecha.day.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hoy) MaterialTheme.colorScheme.onPrimary else if (inhabil) tenue else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(Modifier.size(width = 40.dp, height = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)) {
                    if (dia.vencidos > 0) Punto(x.lacre)
                    if (dia.plazos > 0) Punto(x.ambarPunto)
                    if (dia.audiencias > 0) Punto(x.sello)
                    if (dia.visitas > 0) Punto(x.musgo)
                }
            }
        }
    }
    // Carga por día (plazos + audiencias + visitas), alineada con las siete columnas.
    if (barras) BarrasSemana(dias.map { it.plazos + it.vencidos + it.audiencias + it.visitas }, dias.map { it.vencidos > 0 })
    }
}

@Composable
fun Punto(color: Color) = Box(Modifier.size(6.dp).clip(CircleShape).background(color))

@Composable
fun LeyendaPunto(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Punto(color)
        Text(texto, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
