package pe.expedita.ui.reportes

import pe.expedita.ui.esCompacto
import pe.expedita.ui.componentes.BotonContorno
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.expedita.application.generarCSV
import pe.expedita.domain.DatosReporte
import pe.expedita.domain.FiltrosReporte
import pe.expedita.domain.Periodo
import pe.expedita.domain.calcularReporte
import pe.expedita.domain.rangoDePeriodo
import pe.expedita.domain.shared.compararEs
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.fecha
import pe.expedita.ui.plataforma.guardarArchivo

private val PERIODOS = listOf(
    Periodo.ESTE_MES to "Este mes",
    Periodo.MES_ANTERIOR to "Mes anterior",
    Periodo.DIAS_30 to "Últimos 30 días",
    Periodo.DIAS_90 to "Últimos 90 días",
    Periodo.ESTE_ANIO to "Este año",
)

private const val TODOS = ""

/** RF-41: reportes de acciones por abogado, cliente y periodo (Reportes.tsx). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaReportes() {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    var periodo by remember { mutableStateOf(Periodo.DIAS_90) }
    var responsable by remember { mutableStateOf(TODOS) }
    var cliente by remember { mutableStateOf(TODOS) }

    val responsables = remember(d) { d.acciones.map { it.responsable }.filter { it.isNotEmpty() }.distinct().sortedWith { a, b -> compararEs(a, b) } }
    val clientes = remember(d) {
        d.expedientes.mapNotNull { (it.cliente ?: "").ifEmpty { it.demandante } }.filter { it.isNotEmpty() }.distinct().sortedWith { a, b -> compararEs(a, b) }
    }
    val rango = rangoDePeriodo(periodo, d.hoy)
    val r = remember(d, periodo, responsable, cliente) {
        calcularReporte(
            DatosReporte(d.acciones, d.notificaciones, d.audiencias, d.expedientes),
            FiltrosReporte(rango.desde, rango.hasta, responsable.ifEmpty { null }, cliente.ifEmpty { null }),
        )
    }

    fun exportar() {
        val filas = r.acciones.sortedBy { it.fecha }.map { a ->
            val e = d.expPorId[a.expedienteId]
            linkedMapOf<String, Any?>(
                "Fecha" to a.fecha.toString(),
                "Responsable" to a.responsable,
                "Tipo" to a.tipo.texto,
                "Código" to (e?.codigo ?: ""),
                "Expediente" to (e?.numero ?: ""),
                "Cliente" to (e?.cliente ?: ""),
                "Detalle" to a.descripcion,
            )
        }
        if (!guardarArchivo("expedita-reporte-${rango.desde}-a-${rango.hasta}.csv", "text/csv;charset=utf-8", generarCSV(filas).encodeToByteArray())) avisar("La descarga de archivos aún no está disponible en esta plataforma.")
    }

    val ind = r.indicadores
    val indicadores = listOf(
        Triple("Acciones registradas", ind.acciones.toString(), ""),
        Triple("Expedientes impulsados", ind.expedientesImpulsados.toString(), ""),
        Triple("Notificaciones atendidas", ind.notificacionesAtendidas.toString(), ""),
        Triple("Atendidas a tiempo", ind.aTiempo?.toString() ?: "—", if (ind.aTiempo != null) "%" else ""),
        Triple("Audiencias realizadas", ind.audienciasRealizadas.toString(), ""),
    )

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                EncabezadoPagina(
                    "Reportes",
                    "Del ${fecha(rango.desde)} al ${fecha(rango.hasta)}",
                    acciones = { BotonContorno("Exportar CSV", ::exportar, habilitado = r.acciones.isNotEmpty()) },
                    ayuda = "reportes",
                )

                val filtros: @Composable (Modifier) -> Unit = { m ->
                    Selector("Periodo", periodo, PERIODOS.map { it.first }, { p -> PERIODOS.first { it.first == p }.second }, m) { periodo = it }
                    Selector("Abogado", responsable, listOf(TODOS) + responsables, { it.ifEmpty { "Todo el equipo" } }, m) { responsable = it }
                    Selector("Cliente", cliente, listOf(TODOS) + clientes, { it.ifEmpty { "Todos los clientes" } }, m) { cliente = it }
                }
                if (!esCompacto()) {
                    Row(Modifier.padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { filtros(Modifier.weight(1f)) }
                } else {
                    Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { filtros(Modifier.fillMaxWidth()) }
                }

                FlowRow(Modifier.fillMaxWidth().padding(bottom = 32.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for ((k, v, sufijo) in indicadores) {
                        Card(
                            Modifier.widthIn(min = 150.dp, max = 220.dp).weight(1f),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v + sufijo, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }
                }

                if (r.acciones.isEmpty()) {
                    EstadoVacio("No hay acciones en este periodo", Pose.PENSANDO, texto = "Prueba con otro periodo o quita los filtros.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        Grafico(
                            "Acciones por semana",
                            "Toca una barra para ver el detalle.",
                            tabla = { TablaSimple(listOf("Semana del", "Acciones"), r.porSemana.map { listOf(fecha(it.inicio), it.n.toString()) }) },
                        ) { BarrasSemanales(r.porSemana) }

                        val a: @Composable () -> Unit = {
                            Grafico("Por abogado", tabla = { TablaSimple(listOf("Abogado", "Acciones"), r.porResponsable.map { listOf(it.clave, it.n.toString()) }) }) {
                                BarrasHorizontales(r.porResponsable, "acción" to "acciones")
                            }
                        }
                        val b: @Composable () -> Unit = {
                            Grafico("Por tipo de acción", tabla = { TablaSimple(listOf("Tipo", "Acciones"), r.porTipo.map { listOf(it.clave, it.n.toString()) }) }) {
                                BarrasHorizontales(r.porTipo, "acción" to "acciones")
                            }
                        }
                        if (LocalAnchoAmplio.current) {
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Column(Modifier.weight(1f)) { a() }
                                Column(Modifier.weight(1f)) { b() }
                            }
                        } else {
                            a(); b()
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Por cliente  ${r.porCliente.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 4.dp))
                            Card(
                                Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                        Text("Cliente", Modifier.weight(3f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Acciones", Modifier.weight(1.2f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                                        Text("Exp.", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                                        Text("Última", Modifier.weight(1.6f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                                    }
                                    Separador()
                                    for (x in r.porCliente.take(25)) {
                                        Row(Modifier.fillMaxWidth().clickable { cliente = x.cliente }.padding(vertical = 8.dp)) {
                                            Text(x.cliente, Modifier.weight(3f), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                            Text(x.n.toString(), Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                                            Text(x.expedientes.toString(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                                            Text(fecha(x.ultima), Modifier.weight(1.6f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                                        }
                                        Separador()
                                    }
                                    if (r.porCliente.size > 25) {
                                        Text("Se muestran los 25 con más acciones. El CSV incluye todo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                                    }
                                }
                            }
                            if (cliente.isNotEmpty()) {
                                Row(Modifier.padding(horizontal = 4.dp)) {
                                    Text("Filtrado por $cliente · ", style = MaterialTheme.typography.bodyMedium)
                                    Text("quitar filtro", Modifier.clickable { cliente = TODOS }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
