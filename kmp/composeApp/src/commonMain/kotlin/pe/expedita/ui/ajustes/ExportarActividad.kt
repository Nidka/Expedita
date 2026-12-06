package pe.expedita.ui.ajustes

import pe.expedita.ui.esCompacto
import pe.expedita.ui.componentes.BotonContorno
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.Instant
import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toLocalDateTime
import pe.expedita.application.RegistroAuditoria
import pe.expedita.application.generarCSV
import pe.expedita.domain.CambioAuditado
import pe.expedita.domain.Miembro
import pe.expedita.domain.describirCambio
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fase2b.TituloTarjeta
import pe.expedita.ui.fechaMuyCorta
import pe.expedita.ui.plataforma.guardarArchivo

private const val MIME_CSV = "text/csv;charset=utf-8"

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PestanaExportar() {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current

    fun entregar(nombre: String, csv: String) {
        if (!guardarArchivo(nombre, MIME_CSV, csv.encodeToByteArray())) avisar("La descarga de archivos aún no está disponible en esta plataforma.")
    }

    fun exportarAcciones() {
        val filas = d.acciones.sortedByDescending { it.fecha }.map { a ->
            val e = d.expPorId[a.expedienteId]
            linkedMapOf<String, Any?>(
                "Fecha" to a.fecha.toString(),
                "Código" to (e?.codigo ?: ""),
                "Expediente" to (e?.numero ?: ""),
                "Cliente" to (e?.cliente ?: ""),
                "Tipo" to a.tipo.texto,
                "Detalle" to a.descripcion,
                "Responsable" to a.responsable,
                "Cargo" to (a.cargo ?: ""),
                "Próxima acción" to (a.proxima ?: ""),
                "Fecha próxima" to (a.proximaFecha?.toString() ?: ""),
                "Cumplida" to if (a.proximaCumplida) "Sí" else "No",
                "Origen" to a.origen.valor,
            )
        }
        if (filas.isEmpty()) return avisar("Aún no hay acciones.")
        entregar("expedita-acciones-${d.hoy}.csv", generarCSV(filas))
    }

    fun exportarExpedientes() {
        val filas = d.expedientes.map { e ->
            linkedMapOf<String, Any?>(
                "Código" to (e.codigo ?: ""),
                "Número" to e.numero,
                "Estado" to e.estado.valor,
                "Vía" to e.via.id,
                "Etapa" to (e.etapa ?: ""),
                "Materia" to (e.materia ?: ""),
                "Cliente" to (e.cliente ?: ""),
                "Demandante" to (e.demandante ?: ""),
                "Demandado" to (e.demandado ?: ""),
                "Juzgado" to (e.organo ?: ""),
                "Especialista" to (e.especialista ?: ""),
                "Distrito" to (e.distrito ?: ""),
                "Notas" to (e.notas ?: ""),
            )
        }
        entregar("expedita-expedientes-${d.hoy}.csv", generarCSV(filas))
    }

    Tarjeta {
        TituloTarjeta("Exportar", "Archivos CSV que abren en Excel o se suben a Google Sheets. Además hay respaldo automático cada noche.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonContorno("Acciones (.csv)", ::exportarAcciones)
            BotonContorno("Expedientes (.csv)", ::exportarExpedientes)
        }
    }
}

/** Lima es UTC−5 todo el año. */
private val LIMA = UtcOffset(hours = -5)

private fun horaLima(iso: String): String {
    val i = runCatching { Instant.parse(iso) }.getOrNull() ?: return iso
    val l = i.toLocalDateTime(FixedOffsetTimeZone(LIMA))
    return "${fechaMuyCorta(l.date)} ${l.hour.toString().padStart(2, '0')}:${l.minute.toString().padStart(2, '0')}"
}

/** RF-39: historial de cambios del estudio, en frases legibles. */
@Composable
internal fun PestanaActividad() {
    val estudio = LocalEstudio.current
    var registros by remember { mutableStateOf<List<RegistroAuditoria>?>(null) }
    var miembros by remember { mutableStateOf<List<Miembro>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            registros = estudio.c.auditoria.recientes(150)
            miembros = estudio.c.equipo.miembros()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "No se pudo cargar la actividad."
        }
    }

    fun nombre(u: String?) = miembros.firstOrNull { it.userId == u }?.nombre ?: if (u != null) "Ex-miembro" else "Sistema"

    val r = registros
    when {
        error != null -> Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        r == null -> Text("Cargando actividad…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        r.isEmpty() -> EstadoVacio("Aún no hay actividad registrada", Pose.LIBROS)
        else -> Tarjeta {
            TituloTarjeta("Actividad reciente", "Los últimos 150 cambios: quién hizo qué y cuándo. Solo lo ven los administradores.")
            val amplio = !esCompacto()
            for (x in r) {
                val frase = describirCambio(CambioAuditado(x.tabla, x.operacion, x.antes, x.despues))
                if (amplio) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(horaLima(x.en), Modifier.width(120.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(nombre(x.usuario), Modifier.width(160.dp), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1)
                        Text(frase, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text("${horaLima(x.en)} · ${nombre(x.usuario)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(frase, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Separador()
            }
        }
    }
}
