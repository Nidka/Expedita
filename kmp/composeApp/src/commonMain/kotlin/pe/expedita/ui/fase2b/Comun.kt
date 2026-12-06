package pe.expedita.ui.fase2b

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.domain.shared.compararEs
import pe.expedita.ui.Datos
import pe.expedita.ui.componentes.Codigo
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.partes
import pe.expedita.ui.tema.ExpeditaTema

/** Color de las barras de los gráficos (`--grafico` de index.css). */
@Composable
fun colorGrafico(): Color = if (ExpeditaTema.colores.oscuro) Color(0xFFD9707A) else Color(0xFFA8323F)

/** Campo de texto con etiqueta, ayuda y error (el `Campo` + `Input`/`Textarea` de la web). */
@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    ayuda: String? = null,
    error: String? = null,
    lineas: Int = 1,
    maxLineas: Int = lineas,
    clave: Boolean = false,
    serif: Boolean = false,
    mono: Boolean = false,
    habilitado: Boolean = true,
    teclado: KeyboardType = KeyboardType.Text,
    marcador: String? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        modifier = modifier.fillMaxWidth(),
        enabled = habilitado,
        isError = error != null,
        singleLine = lineas == 1,
        minLines = lineas,
        maxLines = if (lineas == 1) 1 else maxOf(maxLineas, lineas),
        visualTransformation = if (clave) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (clave) KeyboardType.Password else teclado),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = if (serif) FontFamily.Serif else if (mono) FontFamily.Monospace else FontFamily.Default,
        ),
        placeholder = marcador?.let { { Text(it) } },
        supportingText = (error ?: ayuda)?.let { { Text(it) } },
        shape = MaterialTheme.shapes.small,
    )
}

/** Diálogo con título, descripción y botones (el `Dialog` de la web). */
@Composable
fun Dialogo(
    titulo: String,
    alCerrar: () -> Unit,
    descripcion: String? = null,
    botones: @Composable () -> Unit,
    contenido: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (descripcion != null) Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                contenido()
            }
        },
        confirmButton = { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { botones() } },
    )
}

/** Pregunta de confirmación (el `window.confirm` de la web). */
@Composable
fun Confirmar(
    texto: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit,
    etiqueta: String = "Continuar",
    destructivo: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        text = { Text(texto) },
        confirmButton = {
            Button(
                onClick = alConfirmar,
                colors = if (destructivo) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors(),
            ) { Text(etiqueta) }
        },
        dismissButton = { TextButton(alCancelar) { Text("Cancelar") } },
    )
}

/** Interruptor con texto a la izquierda. */
@Composable
fun Interruptor(texto: String, valor: Boolean, alCambiar: (Boolean) -> Unit, modifier: Modifier = Modifier, detalle: String? = null, habilitado: Boolean = true) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(valor, alCambiar, enabled = habilitado)
    }
}

/** Texto de un solo uso para copiar al portapapeles. */
@Suppress("DEPRECATION")
@Composable
fun rememberCopiar(): (String) -> Unit {
    val portapapeles = LocalClipboardManager.current
    return { texto -> portapapeles.setText(AnnotatedString(texto)) }
}

private fun coincide(e: Expediente, q: String): Boolean {
    val k = q.trim().lowercase()
    if (k.isEmpty()) return true
    return listOf(e.numero, e.codigo, e.cliente, e.demandante, e.demandado, e.organo).any { it?.lowercase()?.contains(k) == true }
}

/** Elige un expediente buscando por número, código o partes (el `SelectorExpediente` de la web). */
@Composable
fun SelectorExpedienteCampo(
    datos: Datos,
    valor: Id?,
    alCambiar: (Expediente?) -> Unit,
    etiqueta: String = "Expediente",
    modifier: Modifier = Modifier,
    soloActivos: Boolean = false,
) {
    var busqueda by remember { mutableStateOf("") }
    val elegido = valor?.let { datos.expPorId[it] }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (elegido != null) {
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(etiquetaExp(elegido), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        Text(partes(elegido), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    TextButton({ alCambiar(null); busqueda = "" }) { Text("Cambiar") }
                }
            }
        } else {
            CampoTexto(busqueda, { busqueda = it }, etiqueta, marcador = "Número, código o cliente")
            val lista = datos.expedientes
                .filter { (!soloActivos || it.estado == pe.expedita.domain.EstadoExpediente.ACTIVO) && coincide(it, busqueda) }
                .sortedWith { a, b -> compararEs(a.codigo ?: a.numero, b.codigo ?: b.numero) }
                .take(6)
            if (busqueda.isNotBlank() || datos.expedientes.size <= 12) {
                Card(
                    Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    if (lista.isEmpty()) {
                        Text("Sin resultados.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    for (e in lista) {
                        Row(
                            Modifier.fillMaxWidth().clickable { alCambiar(e) }.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!e.codigo.isNullOrEmpty()) Codigo(e.codigo!!)
                            Column(Modifier.weight(1f)) {
                                Text(e.numero, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                Text(partes(e), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        Separador()
                    }
                }
            }
        }
    }
}

/** Pestañas como botones segmentados (el `role="tablist"` de la web). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T> Pestanas(opciones: List<T>, elegida: T, texto: (T) -> String, alElegir: (T) -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (o in opciones) {
            androidx.compose.material3.FilterChip(
                selected = o == elegida,
                onClick = { alElegir(o) },
                label = { Text(texto(o)) },
            )
        }
    }
}
