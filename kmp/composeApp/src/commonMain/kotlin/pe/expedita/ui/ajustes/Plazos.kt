package pe.expedita.ui.ajustes

import pe.expedita.ui.componentes.BotonPrimario
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import pe.expedita.application.Cambios
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.shared.esFechaISO
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fase2b.CampoTexto
import pe.expedita.ui.fase2b.TituloTarjeta
import pe.expedita.ui.fecha

@Composable
internal fun PestanaPlazos() {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var dias by remember { mutableStateOf(d.config.diasSinMovimiento.toString()) }
    var inhabiles by remember { mutableStateOf(d.config.diasInhabiles.joinToString("\n")) }

    fun guardar() {
        val lista = inhabiles.split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }.distinct()
        val malas = lista.filter { !esFechaISO(it) }
        if (malas.isNotEmpty()) return avisar("Fechas no válidas: ${malas.joinToString(", ")}. Usa AAAA-MM-DD.")
        val n = dias.trim().toIntOrNull()
        if (n == null || n < 1 || n > 365) return avisar("El umbral debe ser un número entre 1 y 365.")
        alcance.launch {
            try {
                estudio.c.config.guardar(
                    Cambios<ConfigOrg>()
                        .fijar("dias_sin_movimiento", n)
                        .fijar("dias_inhabiles", JsonArray(lista.sorted().map { JsonPrimitive(it) })),
                )
                avisar("Ajustes de plazos guardados")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar")
            }
        }
    }

    val feriados = d.tablas.feriados
    val anioActual = d.hoy.year
    val ultimoAnio = feriados.lastOrNull()?.fecha?.year

    PanelesAjustes(
        {
            Tarjeta {
                TituloTarjeta("Cómputo y alertas")
                CampoTexto(dias, { dias = it }, "Alertar «sin movimiento» desde (días)", teclado = KeyboardType.Number)
                CampoTexto(
                    inhabiles,
                    { inhabiles = it },
                    "Días inhábiles adicionales",
                    lineas = 6,
                    maxLineas = 12,
                    mono = true,
                    ayuda = "Uno por línea, formato AAAA-MM-DD. Ej.: días no laborables del Poder Judicial o de la corte.",
                )
                BotonPrimario("Guardar", ::guardar)
            }
        },
        {
            Tarjeta {
                TituloTarjeta(
                    "Feriados nacionales cargados",
                    "Cubre hasta ${ultimoAnio ?: "—"}." + if (ultimoAnio != null && ultimoAnio <= anioActual) " Hay que cargar los feriados del próximo año." else "",
                )
                Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (f in feriados.filter { it.fecha.year >= anioActual }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(f.nombre, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Text(fecha(f.fecha), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
    )
}
