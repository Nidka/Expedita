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
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextOverflow
import pe.expedita.ui.componentes.FilasFantasma
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.PlantillaTablero
import pe.expedita.ui.plural
import pe.expedita.ui.tema.IconosEstudio
import pe.expedita.ui.tema.tweenCorto
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.componentes.Pagina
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

    val x = ExpeditaTema.colores
    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            PlantillaTablero(
                encabezado = {
                    EncabezadoPagina(
                        "Reportes",
                        "Del ${fecha(rango.desde)} al ${fecha(rango.hasta)}",
                        acciones = { BotonContorno("Exportar CSV", ::exportar, habilitado = r.acciones.isNotEmpty()) },
                        ayuda = "reportes",
                    )
                },
                captura = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        val filtros: @Composable (Modifier) -> Unit = { m ->
                            Selector("Periodo", periodo, PERIODOS.map { it.first }, { p -> PERIODOS.first { it.first == p }.second }, m) { periodo = it }
                            Selector("Abogado", responsable, listOf(TODOS) + responsables, { it.ifEmpty { "Todo el equipo" } }, m) { responsable = it }
                            Selector("Cliente", cliente, listOf(TODOS) + clientes, { it.ifEmpty { "Todos los clientes" } }, m) { cliente = it }
                        }
                        if (!esCompacto()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { filtros(Modifier.weight(1f)) }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { filtros(Modifier.fillMaxWidth()) }
                        }
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for ((k, v, sufijo) in indicadores) {
                                Column(
                                    Modifier.widthIn(min = 150.dp, max = 240.dp).weight(1f)
                                        .clip(MaterialTheme.shapes.large).background(x.hoja).border(1.dp, x.linea, MaterialTheme.shapes.large).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(k, style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(v + sufijo, style = MaterialTheme.typography.headlineMedium)
                                    // Tendencia de 8 semanas: solo las acciones tienen serie semanal en el reporte.
                                    if (k == "Acciones registradas" && r.porSemana.size >= 2) pe.expedita.ui.componentes.Sparkline(r.porSemana.takeLast(8).map { it.n }, etiqueta = "Últimas 8 semanas, acciones")
                                }
                            }
                        }
                        pe.expedita.ui.componentes.TuSemana(d, d.hoy)
                    }
                },
                principal = {
                    when {
                        d.cargando && d.acciones.isEmpty() -> FilasFantasma(4)
                        r.acciones.isEmpty() -> EstadoVacio("No hay acciones en este periodo", icono = IconosEstudio.Reportes, detalle = "Prueba con otro periodo o quita los filtros.")
                        else -> Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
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
                        }
                    }
                },
                contexto = {
                    if (r.acciones.isNotEmpty()) {
                        Column(Modifier.animateContentSize(tweenCorto()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Por cliente  ${r.porCliente.size}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
                            Lista {
                                for (c in r.porCliente.take(25)) {
                                    Column(Modifier.fillMaxWidth().clickable { cliente = c.cliente }.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(c.cliente, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${plural(c.n, "acción", "acciones")} · ${c.expedientes} exp. · última ${fecha(c.ultima)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = x.grafito,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Separador()
                                }
                            }
                            if (r.porCliente.size > 25) {
                                Text("Se muestran los 25 con más acciones. El CSV incluye todo.", style = MaterialTheme.typography.bodySmall, color = x.grafito, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                            if (cliente.isNotEmpty()) {
                                Row(Modifier.padding(horizontal = 4.dp)) {
                                    Text("Filtrado por $cliente · ", style = MaterialTheme.typography.bodyMedium)
                                    Text("quitar filtro", Modifier.clickable { cliente = TODOS }, color = x.sello, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}
