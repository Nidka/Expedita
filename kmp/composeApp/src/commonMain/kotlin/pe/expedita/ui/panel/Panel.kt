package pe.expedita.ui.panel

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.expedita.domain.calcularPanel
import pe.expedita.domain.lunesDe
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.domain.shared.sumarDias
import pe.expedita.ui.componentes.ConEsqueleto
import pe.expedita.ui.componentes.EsqueletoPanel
import pe.expedita.ui.componentes.Sparkline
import pe.expedita.ui.componentes.TuSemana
import pe.expedita.domain.DatosReporte
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.Codigo
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fecha
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.plural
import pe.expedita.ui.reportes.BarrasHorizontales
import pe.expedita.ui.reportes.BarrasSemanales
import pe.expedita.ui.reportes.Grafico
import pe.expedita.ui.reportes.TablaSimple
import pe.expedita.ui.tema.ExpeditaTema

private class Kpi(val etiqueta: String, val valor: Int, val nota: String? = null, val a: String, val alerta: Boolean = false, val tendencia: List<Int>? = null)

/**
 * Panel: el estado de la cartera del estudio de un vistazo (Panel.tsx).
 *
 * @param alAbrirExpediente abre la ficha de un expediente
 * @param alIr navega a una sección por su ruta de la web: «/expedientes», «/reportes», «/bandeja», «/agenda»
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaPanel(alAbrirExpediente: (String) -> Unit, alIr: (String) -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val p = remember(d) {
        calcularPanel(DatosReporte(d.acciones, d.notificaciones, d.audiencias, d.expedientes), d.contexto, d.ultimaAccion)
    }
    val i = p.indicadores
    // Tendencia de 8 semanas: acciones registradas (del propio Panel) y audiencias por semana (de las fechas de audiencias).
    // Las demás métricas son fotos del día y no tienen historial, por eso no llevan línea.
    val accionesSemanales = remember(p) { p.semanas.takeLast(8).map { it.n } }
    val audienciasSemanales = remember(d.audiencias, d.hoy) {
        val inicio = sumarDias(lunesDe(d.hoy), -7 * 7)
        val cuenta = IntArray(8)
        for (a in d.audiencias) { val k = diferenciaDias(inicio, a.fecha); if (k >= 0) { val s = k / 7; if (s < 8) cuenta[s]++ } }
        cuenta.toList()
    }

    ConEsqueleto(d.cargando, { EsqueletoPanel() }) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                if (!d.cargando && i.activos == 0) {
                    EncabezadoPagina("Panel", ayuda = "panel")
                    EstadoVacio(
                        "Aún no hay expedientes activos",
                        detalle = "Carga el cuadro de Excel o agrega expedientes y aquí verás el estado de la cartera.",
                    )
                    return@Column
                }
                EncabezadoPagina("Panel", "Estado de la cartera al ${fechaLarga(d.hoy).lowercase()}", ayuda = "panel")

                val kpis = listOf(
                    Kpi("Expedientes activos", i.activos, a = "/expedientes"),
                    Kpi("Impulsados en 30 días", i.impulsados30, i.porcentajeImpulsados?.let { "$it% de los activos" }, "/reportes", tendencia = accionesSemanales),
                    Kpi("Sin movimiento", i.sinMovimiento, "Más de ${d.config.diasSinMovimiento} días", "/expedientes", i.sinMovimiento > 0),
                    Kpi(
                        "Plazos esta semana",
                        i.plazosSemana,
                        if (i.vencidos > 0) "${plural(i.vencidos, "vencido", "vencidos")} sin atender" else "Ninguno vencido",
                        "/bandeja",
                        i.vencidos > 0,
                    ),
                    Kpi("Audiencias en 30 días", i.audiencias30, a = "/agenda", tendencia = audienciasSemanales),
                )
                FlowRow(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (k in kpis) {
                        Card(
                            Modifier.widthIn(min = 150.dp, max = 220.dp).weight(1f).clickable { alIr(k.a) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(k.etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    k.valor.toString(),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (k.alerta) ExpeditaTema.colores.advertenciaTexto else MaterialTheme.colorScheme.onSurface,
                                )
                                if (k.nota != null) Text(k.nota, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (k.tendencia != null) Sparkline(k.tendencia, etiqueta = "Últimas 8 semanas, ${k.etiqueta}")
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    TuSemana(d, d.hoy)
                    Grafico(
                        "Acciones por semana",
                        "Últimas 12 semanas. Toca una barra para ver el detalle.",
                        tabla = { TablaSimple(listOf("Semana del", "Acciones"), p.semanas.map { listOf(fecha(it.inicio), it.n.toString()) }) },
                    ) { BarrasSemanales(p.semanas) }

                    val doble: @Composable (@Composable () -> Unit, @Composable () -> Unit) -> Unit = { a, b ->
                        if (LocalAnchoAmplio.current) {
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Column(Modifier.weight(1f)) { a() }
                                Column(Modifier.weight(1f)) { b() }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) { a(); b() }
                        }
                    }

                    doble(
                        {
                            Grafico(
                                "Días desde el último movimiento",
                                "Expedientes activos según el tiempo que llevan sin impulso.",
                                tabla = { TablaSimple(listOf("Tramo", "Expedientes"), p.antiguedad.map { listOf(it.clave, it.n.toString()) }) },
                            ) { BarrasHorizontales(p.antiguedad, "expediente" to "expedientes") }
                        },
                        {
                            Tarjeta {
                                Column {
                                    Text("Más tiempo sin impulso", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("Los primeros a revisar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                for (x in p.masQuietos) {
                                    Row(
                                        Modifier.fillMaxWidth().clickable { alAbrirExpediente(x.id) }.padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (!x.codigo.isNullOrEmpty()) Codigo(x.codigo!!)
                                                Mono(x.numero)
                                            }
                                            Text(x.cliente ?: "—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                        Text(
                                            "${x.dias} días",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = if (x.dias > d.config.diasSinMovimiento) ExpeditaTema.colores.advertenciaTexto else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Separador()
                                }
                            }
                        },
                    )

                    doble(
                        {
                            Grafico(
                                "Por etapa",
                                "Expedientes activos en cada etapa del proceso.",
                                tabla = { TablaSimple(listOf("Etapa", "Expedientes"), p.porEtapa.map { listOf(it.clave, it.n.toString()) }) },
                            ) { BarrasHorizontales(p.porEtapa, "expediente" to "expedientes") }
                        },
                        {
                            Grafico(
                                "Por materia",
                                "Las carpetas con más expedientes activos.",
                                tabla = { TablaSimple(listOf("Materia", "Expedientes"), p.porMateria.map { listOf(it.clave, it.n.toString()) }) },
                            ) { BarrasHorizontales(p.porMateria, "expediente" to "expedientes") }
                        },
                    )

                    Grafico(
                        "Actividad del equipo",
                        "Acciones registradas por cada persona en los últimos 30 días.",
                        tabla = { TablaSimple(listOf("Responsable", "Acciones"), p.porResponsable30.map { listOf(it.clave, it.n.toString()) }) },
                    ) { BarrasHorizontales(p.porResponsable30, "acción" to "acciones") }
                }
            }
        }
    }
    }
}
