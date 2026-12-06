package pe.expedita.ui.primerospasos

import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import pe.expedita.domain.guia.PasoGuia
import pe.expedita.ui.ayuda.BotonAyuda
import pe.expedita.ui.ayuda.TEXTO_PASO
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Separador

/** Barra de progreso de la guía (también sirve en Hoy y en Ayuda). */
@Composable
fun BarraProgreso(hechos: Int, total: Int, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(hechos.toFloat() / maxOf(total, 1)).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
    }
}

/**
 * Guía de primeros pasos: lista de tareas con progreso; cada una con por qué, cómo y un botón que lleva al lugar exacto.
 *
 * @param alNavegar recibe rutas de la web («/cuenta», «/ajustes?pestana=importar», «/escritos?membrete=1», «/agenda?suscribir=1», «/registrar»)
 */
@Composable
fun PantallaPrimerosPasos(alNavegar: (String) -> Unit) {
    val g = rememberGuia()
    var abierto by remember { mutableStateOf(g.siguiente?.id?.id) }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                EncabezadoPagina(
                    "Primeros pasos",
                    if (g.esAdmin) "Deja Expedita lista para el estudio. Cada paso se marca solo cuando lo completas." else "Lo básico para empezar a usar Expedita.",
                )
                Card(
                    Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Michi(if (g.completo) Pose.FELIZ else Pose.LIBROS, Modifier.size(72.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                Text(
                                    if (g.completo) "¡Todo listo! Expedita ya trabaja para el estudio." else "${g.hechos} de ${g.total} pasos listos",
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    "${g.hechos * 100 / maxOf(g.total, 1)}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BarraProgreso(g.hechos, g.total)
                            if (g.completo && g.hechos < g.total) {
                                Text(
                                    "Quedan pasos opcionales: hazlos cuando quieras.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    g.pasos.forEachIndexed { i, p ->
                        Paso(
                            paso = p,
                            numero = i + 1,
                            abierto = abierto == p.id.id,
                            alternar = { abierto = if (abierto == p.id.id) null else p.id.id },
                            marcar = { v ->
                                g.marcar(p.id, v)
                                if (v) abierto = g.pasos.firstOrNull { !it.hecho && it.id != p.id }?.id?.id
                            },
                            alNavegar = alNavegar,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Paso(paso: PasoGuia, numero: Int, abierto: Boolean, alternar: () -> Unit, marcar: (Boolean) -> Unit, alNavegar: (String) -> Unit) {
    val t = TEXTO_PASO[paso.id.id] ?: return
    val esRecorrido = t.accion.a == "#recorrido"
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (abierto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = alternar).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(if (paso.hecho) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (paso.hecho) "✓" else "$numero",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (paso.hecho) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    t.titulo + if (paso.hecho) " (listo)" else "",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (paso.hecho) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (paso.hecho) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    (if (paso.opcional) "Opcional · " else "") + "${t.minutos} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(if (abierto) "−" else "+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (abierto) {
            Separador()
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(t.porQue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    t.como.forEachIndexed { i, c ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${i + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(c, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    BotonPrimario(t.accion.texto, { if (esRecorrido) abrirRecorrido() else alNavegar(t.accion.a) })
                    t.tema?.let { BotonAyuda(it, alNavegar) }
                    if (!paso.automatico) {
                        if (paso.hecho) BotonTexto("Desmarcar", { marcar(false) })
                        else BotonTexto("✓ ${t.marcar ?: "Ya lo hice"}", { marcar(true) })
                    }
                }
                if (paso.automatico && !paso.hecho) {
                    Text("Se marcará solo cuando esté hecho.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
