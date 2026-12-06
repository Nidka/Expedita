package pe.expedita.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.expedita.ui.componentes.DialogoForm

/** Acciones de creación: una sola tecla, desde cualquier pantalla (ATAJOS_CREAR de atajos.tsx). */
internal class AtajoCrear(val tecla: Char, val texto: String)

internal val ATAJOS_CREAR = listOf(
    AtajoCrear('r', "Registrar acción"),
    AtajoCrear('n', "Nueva notificación"),
    AtajoCrear('e', "Nuevo expediente"),
    AtajoCrear('a', "Programar audiencia"),
)

/** Tecla dibujada como en el teclado. */
@Composable
private fun Tecla(texto: String) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(
            texto,
            Modifier.padding(horizontal = 6.dp, vertical = 2.dp).widthIn(min = 12.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Combinacion(teclas: List<String>, separador: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        teclas.forEachIndexed { i, t ->
            if (i > 0) Text(separador, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Tecla(t)
        }
    }
}

/** Una sección a ir: la tecla va tras «G». */
internal class AtajoIr(val tecla: Char, val texto: String)

private class Fila(val texto: String, val teclas: List<String>, val separador: String = "luego")

@Composable
internal fun DialogoAtajos(irA: List<AtajoIr>, alCerrar: () -> Unit) {
    val grupos = listOf(
        "General" to listOf(
            Fila("Buscar expedientes, secciones y ayuda", listOf("Ctrl", "K"), "+"),
            Fila("Buscar (también)", listOf("/")),
            Fila("Abrir Ajustes → Accesibilidad", listOf("Ctrl", ","), "+"),
            Fila("Ver estos atajos", listOf("?")),
            Fila("Cambiar entre tema claro y oscuro", listOf("T")),
            Fila("Cerrar ventanas y paneles", listOf("Esc")),
        ),
        "Crear" to ATAJOS_CREAR.map { Fila(it.texto, listOf(it.tecla.uppercase())) },
        "Ir a" to irA.map { Fila(it.texto, listOf("G", it.tecla.uppercase())) },
    )
    DialogoForm(
        "Atajos de teclado",
        alCerrar,
        "Funcionan en cualquier pantalla mientras no estés escribiendo en un campo.",
        pie = { TextButton(alCerrar) { Text("Cerrar") } },
    ) {
        for ((titulo, filas) in grupos) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    titulo.uppercase(),
                    Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                filas.forEachIndexed { i, f ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f.texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Combinacion(f.teclas, f.separador)
                    }
                }
            }
        }
    }
}
