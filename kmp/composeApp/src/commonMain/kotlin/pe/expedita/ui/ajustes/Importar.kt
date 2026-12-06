package pe.expedita.ui.ajustes

import pe.expedita.ui.componentes.BotonContorno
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.application.casosuso.importarExpedientes
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.expediente.ResultadoImportacion
import pe.expedita.domain.expediente.importarCuadro
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fase2b.TituloTarjeta
import pe.expedita.ui.plataforma.seleccionarArchivo
import pe.expedita.ui.plataforma.seleccionarArchivoDisponible
import pe.expedita.ui.plural

private class Archivo(val nombre: String, val bytes: ByteArray)

private fun quitarTildesMin(s: String) = pe.expedita.domain.shared.quitarTildes(s).lowercase().trim()

/** Hoja más probable según su nombre (p. ej. «con codigo» como principal y «sin codigo» como actualizada). */
private fun sugerirHojas(hojas: List<String>): Pair<String, String> {
    val principal = hojas.firstOrNull { Regex("con codigo|laboral").containsMatchIn(quitarTildesMin(it)) } ?: hojas.firstOrNull() ?: ""
    val actualizada = hojas.firstOrNull { it != principal && Regex("sin codigo|actualiz").containsMatchIn(quitarTildesMin(it)) } ?: ""
    return principal to actualizada
}

private const val SIN_HOJA = ""

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PestanaImportar() {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var archivo by remember { mutableStateOf<Archivo?>(null) }
    var hojas by remember { mutableStateOf<List<String>>(emptyList()) }
    var principal by remember { mutableStateOf("") }
    var actualizada by remember { mutableStateOf("") }
    var otro by remember { mutableStateOf<Archivo?>(null) }
    var hojasOtro by remember { mutableStateOf<List<String>>(emptyList()) }
    var incluirSinCodigo by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<ResultadoImportacion?>(null) }
    var trabajando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun elegirArchivo() {
        seleccionarArchivo(".xlsx") { nombre, bytes ->
            archivo = Archivo(nombre, bytes)
            resultado = null
            error = null
            hojas = emptyList()
            alcance.launch {
                try {
                    val h = c.excel.hojas(bytes)
                    if (h.isEmpty()) throw IllegalStateException("El archivo no tiene hojas que se puedan importar.")
                    hojas = h
                    val s = sugerirHojas(h)
                    principal = s.first
                    actualizada = s.second
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: "No se pudo leer el archivo."
                }
            }
        }
    }

    fun elegirOtro() {
        seleccionarArchivo(".xlsx") { nombre, bytes ->
            otro = Archivo(nombre, bytes)
            resultado = null
            alcance.launch {
                try {
                    val h = c.excel.hojas(bytes)
                    hojasOtro = h
                    actualizada = if (principal in h) principal else (h.firstOrNull() ?: "")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: "No se pudo leer el archivo."
                }
            }
        }
    }

    fun revisar() {
        val a = archivo ?: return
        if (principal.isEmpty()) return
        trabajando = true
        error = null
        alcance.launch {
            try {
                val filasP = c.excel.leerHoja(a.bytes, principal)
                val fuente = otro ?: a
                val filasA = if (actualizada.isNotEmpty()) c.excel.leerHoja(fuente.bytes, actualizada) else emptyList()
                resultado = importarCuadro(filasP, filasA)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo leer el cuadro."
            } finally {
                trabajando = false
            }
        }
    }

    fun confirmar() {
        val r = resultado ?: return
        trabajando = true
        alcance.launch {
            try {
                val lista = if (incluirSinCodigo) r.expedientes + r.soloEnActualizado else r.expedientes
                val res = importarExpedientes(c, lista)
                avisar(
                    plural(res.creados, "expediente importado", "expedientes importados") +
                        if (res.omitidos.isNotEmpty()) ". ${res.omitidos.size} ya existían y no se tocaron." else "",
                )
                resultado = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo importar."
            } finally {
                trabajando = false
            }
        }
    }

    val hojasActualizada = if (otro != null) hojasOtro else hojas.filter { it != principal }
    val r = resultado
    val archivados = r?.expedientes?.count { it.estado == EstadoExpediente.ARCHIVADO } ?: 0
    val total = (r?.expedientes?.size ?: 0) + if (incluirSinCodigo) (r?.soloEnActualizado?.size ?: 0) else 0

    Tarjeta {
        TituloTarjeta(
            "Importar cuadro de expedientes",
            "El archivo se lee en tu dispositivo y solo se abren las hojas que elijas. El código interno sale de la hoja principal; si un expediente también está en la hoja actualizada, sus datos más recientes prevalecen.",
        )
        Text("1. Archivo de Excel (.xlsx)", style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonContorno("Elegir archivo", ::elegirArchivo, habilitado = seleccionarArchivoDisponible)
            Text(
                archivo?.nombre ?: if (seleccionarArchivoDisponible) "Ningún archivo" else "Elegir archivos aún no está disponible en esta plataforma.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (hojas.isNotEmpty()) {
            Selector("2. Hoja principal (con código)", principal, hojas, { it.trim() }, Modifier.fillMaxWidth()) { principal = it; resultado = null }
            Selector(
                "Hoja actualizada (sin código, opcional)",
                actualizada,
                listOf(SIN_HOJA) + hojasActualizada,
                { if (it.isEmpty()) "No usar" else it.trim() },
                Modifier.fillMaxWidth(),
            ) { actualizada = it; resultado = null }
            Text("Aporta los datos más recientes de cada expediente.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BotonTexto("¿La hoja actualizada está en otro archivo?", ::elegirOtro)
                if (otro != null) Text(otro!!.nombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))

        if (hojas.isNotEmpty() && r == null) {
            BotonContorno(if (trabajando) "Leyendo…" else "3. Revisar antes de importar", ::revisar, habilitado = !trabajando && principal.isNotEmpty())
        }

        if (r != null) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((k, v) in listOf(
                    "Listos para importar" to r.expedientes.size,
                    "Activos" to r.expedientes.size - archivados,
                    "Archivados" to archivados,
                    "Fusionados" to r.fusionados.size,
                )) {
                    Column {
                        Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(v.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
            if (r.fusionados.isNotEmpty()) {
                Text(
                    "Números repetidos que se unen en un solo expediente: " + r.fusionados.joinToString(" · ") { it.codigos.joinToString(" / ") },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (r.soloEnActualizado.isNotEmpty()) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(incluirSinCodigo, { incluirSinCodigo = it })
                    Column {
                        Text(
                            "Incluir también " + plural(r.soloEnActualizado.size, "expediente que solo está", "expedientes que solo están") + " en la hoja actualizada",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            "Se importan sin código interno; puedes asignárselo después. " + r.soloEnActualizado.joinToString(", ") { it.numero },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (r.descartadas.isNotEmpty()) {
                Column {
                    Text("Filas sin número reconocible (no se importan):", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    for (x in r.descartadas) {
                        Text("• Fila ${x.fila}: «${x.valor}»", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column {
                Text("Los primeros 10", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                for (e in r.expedientes.take(10)) {
                    val et = if (!e.codigo.isNullOrEmpty()) "${e.codigo} · ${e.numero}" else e.numero
                    Text(
                        "$et · ${e.cliente ?: e.demandante ?: "—"} · ${e.etapa ?: "sin etapa"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonPrimario(if (trabajando) "Importando…" else "Importar ${plural(total, "expediente", "expedientes")}", ::confirmar, habilitado = !trabajando)
                BotonTexto("Volver", { resultado = null })
            }
        }
    }
}
