package pe.expedita.ui.componentes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.datetime.LocalDate
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.partes
import pe.expedita.ui.tema.Iconos

private const val MS_DIA = 86_400_000L

/**
 * Campo de fecha con selector de calendario (Material 3). Sustituye a los campos de texto AAAA-MM-DD.
 * Con [opcional] el diálogo ofrece «Quitar fecha».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoFecha(
    valor: LocalDate?,
    alCambiar: (LocalDate?) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    ayuda: String? = null,
    minimo: LocalDate? = null,
    maximo: LocalDate? = null,
    opcional: Boolean = false,
    habilitado: Boolean = true,
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = valor?.let { fecha(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = habilitado,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (opcional) "$etiqueta (opcional)" else etiqueta) },
            placeholder = { Text("Elegir fecha") },
            trailingIcon = { Icon(Iconos.Agenda, contentDescription = null) },
            isError = error != null,
            supportingText = (error ?: ayuda)?.let { { Text(it) } },
        )
        if (habilitado) {
            Box(Modifier.matchParentSize().clickable(role = Role.Button, onClickLabel = "Elegir fecha: $etiqueta") { abierto = true })
        }
    }
    if (abierto) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = valor?.let { it.toEpochDays() * MS_DIA },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val f = LocalDate.fromEpochDays(utcTimeMillis.floorDiv(MS_DIA))
                    return (minimo == null || f >= minimo) && (maximo == null || f <= maximo)
                }

                override fun isSelectableYear(year: Int): Boolean =
                    (minimo == null || year >= minimo.year) && (maximo == null || year <= maximo.year)
            },
        )
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(
                    enabled = estado.selectedDateMillis != null,
                    onClick = {
                        estado.selectedDateMillis?.let { alCambiar(LocalDate.fromEpochDays(it.floorDiv(MS_DIA))) }
                        abierto = false
                    },
                ) { Text("Aceptar") }
            },
            dismissButton = {
                Row {
                    if (opcional && valor != null) TextButton({ alCambiar(null); abierto = false }) { Text("Quitar fecha") }
                    TextButton({ abierto = false }) { Text("Cancelar") }
                }
            },
        ) { DatePicker(estado) }
    }
}

/** Igual que [CampoFecha] para formularios que guardan la fecha como texto `AAAA-MM-DD` (vacío = sin fecha). */
@Composable
fun CampoFechaTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    ayuda: String? = null,
    minimo: LocalDate? = null,
    maximo: LocalDate? = null,
    opcional: Boolean = false,
) {
    CampoFecha(
        valor = pe.expedita.ui.leerFecha(valor),
        alCambiar = { alCambiar(it?.toString() ?: "") },
        etiqueta = etiqueta,
        modifier = modifier,
        error = error,
        ayuda = ayuda,
        minimo = minimo,
        maximo = maximo,
        opcional = opcional,
    )
}

/** Hora «HH:MM» (hora de Lima): se escribe o se elige con el reloj de Material 3 (ícono a la derecha). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoHora(
    valor: String,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    etiqueta: String = "Hora (Lima, opcional)",
    error: String? = null,
) {
    var abierto by remember { mutableStateOf(false) }
    OutlinedTextField(
        valor,
        { t -> alCambiar(t.filter { it.isDigit() || it == ':' }.take(5)) },
        modifier,
        label = { Text(etiqueta) },
        placeholder = { Text("HH:MM") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            IconButton({ abierto = true }) { Icon(Iconos.Posponer, contentDescription = "Elegir hora") }
        },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
    )
    if (abierto) {
        val partes = valor.split(":")
        val h0 = if (horaValida(valor)) partes[0].toInt() else 9
        val m0 = if (horaValida(valor)) partes[1].toInt() else 0
        val estado = rememberTimePickerState(initialHour = h0, initialMinute = m0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { abierto = false },
            title = { Text("Elegir hora (Lima)") },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(estado) } },
            confirmButton = {
                TextButton({
                    alCambiar("${estado.hour.toString().padStart(2, '0')}:${estado.minute.toString().padStart(2, '0')}")
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                Row {
                    if (valor.isNotEmpty()) TextButton({ alCambiar(""); abierto = false }) { Text("Quitar hora") }
                    TextButton({ abierto = false }) { Text("Cancelar") }
                }
            },
        )
    }
}

/** `HH:MM` válido (00:00–23:59). */
fun horaValida(t: String): Boolean {
    val p = t.split(":")
    if (p.size != 2) return false
    val h = p[0].toIntOrNull() ?: return false
    val m = p[1].toIntOrNull() ?: return false
    return p[1].length == 2 && h in 0..23 && m in 0..59
}

/** Casilla con su texto; pulsar el texto también marca. */
@Composable
fun CasillaTexto(marcada: Boolean, alCambiar: (Boolean) -> Unit, texto: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clickable(role = Role.Checkbox) { alCambiar(!marcada) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(marcada, null)
        Text(texto, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Diálogo de formulario: título, descripción, contenido con desplazamiento y pie de botones. */
@Composable
fun DialogoForm(
    titulo: String,
    alCerrar: () -> Unit,
    descripcion: String? = null,
    pie: @Composable RowScope.() -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(12.dp).widthIn(max = 680.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 3.dp,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
                if (descripcion != null) {
                    Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = contenido,
                )
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically, content = pie)
            }
        }
    }
}

/** Elige un expediente buscando por código, número, cliente o partes. */
@Composable
fun SelectorExpediente(
    valor: Id?,
    alCambiar: (Id?) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    soloActivos: Boolean = true,
) {
    val d by LocalEstudio.current.datos.collectAsState()
    var q by remember { mutableStateOf("") }
    val exp = valor?.let { d.expPorId[it] }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (exp != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Expediente", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(etiquetaExp(exp), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                    Text(partes(exp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton({ alCambiar(null); q = "" }) { Text("Cambiar") }
            }
        } else {
            OutlinedTextField(
                q,
                { q = it },
                Modifier.fillMaxWidth(),
                label = { Text("Expediente") },
                placeholder = { Text("Busca por código (LA-04), número o cliente") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
            )
            val t = q.trim().lowercase()
            if (t.isNotEmpty()) {
                val res: List<Expediente> = d.expedientes.filter {
                    (!soloActivos || it.estado == pe.expedita.domain.EstadoExpediente.ACTIVO) &&
                        listOf(it.codigo, it.numero, it.cliente, it.demandante, it.demandado).joinToString(" ") { s -> s ?: "" }.lowercase().contains(t)
                }.take(6)
                if (res.isEmpty()) Text("Ningún expediente coincide.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                for (e in res) {
                    Column(Modifier.fillMaxWidth().clickable { alCambiar(e.id) }.padding(vertical = 6.dp)) {
                        Text(etiquetaExp(e), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        Text(partes(e), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
