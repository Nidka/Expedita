package pe.expedita.ui.fase2b

import pe.expedita.ui.componentes.BotonDestructivo
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.CajaCampo
import pe.expedita.ui.componentes.EtiquetaCampo
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import pe.expedita.ui.tema.anilloFoco

/** Color de las barras de los gráficos: Sello, el único acento. */
@Composable
fun colorGrafico(): Color = ExpeditaTema.colores.sello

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
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val base = if (mono) ExpeditaTema.mono else if (serif) MaterialTheme.typography.bodyMedium.copy(fontFamily = ExpeditaTema.serif) else MaterialTheme.typography.bodyMedium
    val estilo = base.copy(color = MaterialTheme.colorScheme.onSurface)
    EtiquetaCampo(etiqueta, modifier.fillMaxWidth(), error, ayuda) {
        CajaCampo(error = error != null, enfocado = enfocado) {
            BasicTextField(
                value = valor,
                onValueChange = alCambiar,
                modifier = Modifier.weight(1f),
                enabled = habilitado,
                singleLine = lineas == 1,
                minLines = lineas,
                maxLines = if (lineas == 1) 1 else maxOf(maxLineas, lineas),
                visualTransformation = if (clave) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (clave) KeyboardType.Password else teclado),
                textStyle = estilo,
                cursorBrush = SolidColor(ExpeditaTema.colores.sello),
                interactionSource = interaccion,
                decorationBox = { interno ->
                    Box(Modifier.heightIn(min = pe.expedita.ui.tema.altoCampo()).padding(vertical = if (lineas == 1) 0.dp else 10.dp), contentAlignment = if (lineas == 1) Alignment.CenterStart else Alignment.TopStart) {
                        if (valor.isEmpty() && marcador != null) Text(marcador, style = estilo, color = ExpeditaTema.colores.grafito)
                        interno()
                    }
                },
            )
        }
    }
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
    // Misma anatomía en todos los tamaños (centrado de 560 dp o pantalla completa) y con la animación de entrada.
    pe.expedita.ui.componentes.DialogoForm(titulo, alCerrar, descripcion, pie = { botones() }) { contenido() }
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
    // Misma entrada que el resto de diálogos (fundido + escala 0.96) y Esc / clic fuera para cancelar.
    androidx.compose.ui.window.Dialog(alCancelar, propiedadesConfirmacion()) {
        pe.expedita.ui.tema.AparecerDialogo(modificadorConfirmacion()) {
            androidx.compose.material3.Surface(
                Modifier.widthIn(max = 420.dp),
                shape = MaterialTheme.shapes.large,
                color = ExpeditaTema.colores.hoja,
                border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text(texto, style = MaterialTheme.typography.bodyLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        BotonTexto("Cancelar", alCancelar)
                        if (destructivo) BotonDestructivo(etiqueta, alConfirmar) else BotonPrimario(etiqueta, alConfirmar)
                    }
                }
            }
        }
    }
}


/** Interruptor con texto a la izquierda. */
@Composable
fun Interruptor(texto: String, valor: Boolean, alCambiar: (Boolean) -> Unit, modifier: Modifier = Modifier, detalle: String? = null, habilitado: Boolean = true) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(valor, alCambiar, Modifier.anilloFoco(androidx.compose.foundation.shape.CircleShape).semantics { contentDescription = texto }, enabled = habilitado)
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
                colors = CardDefaults.cardColors(containerColor = ExpeditaTema.colores.hoja),
                elevation = CardDefaults.cardElevation(0.dp),
                border = BorderStroke(ExpeditaTema.colores.anchoBordeControl, ExpeditaTema.colores.bordeControl),
) {
                Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(etiquetaExp(elegido), style = ExpeditaTema.mono, maxLines = 1)
                        Text(partes(elegido), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    BotonTexto("Cambiar", { alCambiar(null); busqueda = "" })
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
                    colors = CardDefaults.cardColors(containerColor = ExpeditaTema.colores.hoja),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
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
                                Text(e.numero, style = ExpeditaTema.mono, maxLines = 1)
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

/** Pestañas: subrayado de 2 dp en Tinta bajo la activa; las inactivas en Grafito. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T> Pestanas(opciones: List<T>, elegida: T, texto: (T) -> String, alElegir: (T) -> Unit, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    androidx.compose.foundation.layout.FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        for (o in opciones) {
            val activa = o == elegida
            Column(
                Modifier.heightIn(min = if (pe.expedita.ui.esCompacto()) 48.dp else pe.expedita.ui.tema.altoCampo()).anilloFoco().clickable { alElegir(o) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    texto(o),
                    Modifier.padding(vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (activa) x.tinta else x.grafito,
                )
                Box(Modifier.height(2.dp).fillMaxWidth().background(if (activa) x.tinta else Color.Transparent))
            }
        }
    }
}

/** Confirmaciones cortas: en compacto ocupan todo el ancho con 16 dp de margen; en el resto, el ancho estándar. */
@Composable
fun modificadorConfirmacion(): Modifier =
    if (pe.expedita.ui.esCompacto()) Modifier.fillMaxWidth().padding(horizontal = 16.dp) else Modifier

@Composable
fun propiedadesConfirmacion(): androidx.compose.ui.window.DialogProperties =
    if (pe.expedita.ui.esCompacto()) androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false) else androidx.compose.ui.window.DialogProperties()
