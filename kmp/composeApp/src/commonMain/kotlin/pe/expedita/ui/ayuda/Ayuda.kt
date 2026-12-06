package pe.expedita.ui.ayuda

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.expedita.ui.fase2b.Dialogo
import pe.expedita.ui.tema.ExpeditaTema

/** Cuerpo de un tema de ayuda: secciones con texto, pasos numerados y listas (Ayuda.tsx). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContenidoTema(tema: Tema, alNavegar: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        for (s in tema.secciones) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.titulo != null) Text(s.titulo, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                if (s.texto != null) Text(s.texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                s.pasos.forEachIndexed { j, p ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${j + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(p, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                for (p in s.lista) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.padding(top = 8.dp, start = 4.dp).size(6.dp).clip(CircleShape).background(ExpeditaTema.colores.sello))
                        Text(p, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (tema.enlaces.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (e in tema.enlaces) BotonContorno(e.texto, { alNavegar(e.a) })
            }
        }
    }
}

/**
 * Botón «¿Cómo funciona?» junto al título de cada pantalla: abre la explicación del tema.
 *
 * @param alNavegar recibe rutas de la web («/ayuda», «/registrar», «/ajustes?pestana=sinoe»…)
 */
@Composable
fun BotonAyuda(tema: TemaId, alNavegar: (String) -> Unit, etiqueta: Boolean = true, modifier: Modifier = Modifier) {
    if (TEMA_POR_ID[tema] == null) return
    var abierto by remember { mutableStateOf(false) }
    BotonTexto(if (etiqueta) "? ¿Cómo funciona?" else "?", { abierto = true }, modifier = modifier)
    if (abierto) DialogoAyuda(tema, alNavegar) { abierto = false }
}

/** Diálogo con el tema de ayuda [tema] (lo usan el botón y el menú «⋯» del encabezado). */
@Composable
fun DialogoAyuda(tema: TemaId, alNavegar: (String) -> Unit, alCerrar: () -> Unit) {
    val t = TEMA_POR_ID[tema] ?: return
    Dialogo(
        titulo = t.titulo,
        descripcion = "Ayuda · ${t.grupo}. ${t.resumen}",
        alCerrar = alCerrar,
        botones = {
            BotonTexto("Ver toda la ayuda", { alCerrar(); alNavegar("/ayuda") })
            BotonTexto("Cerrar", alCerrar)
        },
    ) {
        ContenidoTema(t) { alCerrar(); alNavegar(it) }
    }
}
