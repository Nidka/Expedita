package pe.expedita.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.SolidColor
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.anilloFoco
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
import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.runtime.LaunchedEffect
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
import pe.expedita.ui.fechaLarga
import pe.expedita.ui.mes
import pe.expedita.ui.partes
import pe.expedita.ui.tema.Iconos

private const val MS_DIA = 86_400_000L

private fun fechaDe(utcMillis: Long): LocalDate = LocalDate.fromEpochDays(utcMillis.floorDiv(MS_DIA))

/**
 * Textos del calendario. El formato de Material para la web pasa la fecha a la hora local: en Perú (UTC-5)
 * titulaba «noviembre» sobre los días de diciembre.
 */
@OptIn(ExperimentalMaterial3Api::class)
private object FormatoCalendario : DatePickerFormatter {
    override fun formatMonthYear(monthMillis: Long?, locale: CalendarLocale): String? = monthMillis?.let { mes(fechaDe(it)) }

    override fun formatDate(dateMillis: Long?, locale: CalendarLocale, forContentDescription: Boolean): String? =
        dateMillis?.let { fechaDe(it) }?.let { if (forContentDescription) "${fechaLarga(it)} de ${it.year}" else fecha(it) }
}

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
    EtiquetaCampo(if (opcional) "$etiqueta (opcional)" else etiqueta, modifier, error, ayuda) {
        CajaCampo(
            error = error != null,
            enfocado = false,
            modifier = Modifier.anilloFoco(MaterialTheme.shapes.small).clickable(enabled = habilitado, role = Role.Button, onClickLabel = "Elegir fecha: $etiqueta") { abierto = true },
        ) {
            val x = ExpeditaTema.colores
            Text(
                valor?.let { fecha(it) } ?: "Elegir fecha",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = if (valor != null) MaterialTheme.colorScheme.onSurface else x.grafito,
                maxLines = 1,
            )
            Icon(Iconos.Agenda, contentDescription = null, tint = x.grafito, modifier = Modifier.size(18.dp))
        }
    }
    if (abierto) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = valor?.let { it.toEpochDays() * MS_DIA },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val f = fechaDe(utcTimeMillis)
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
                        estado.selectedDateMillis?.let { alCambiar(fechaDe(it)) }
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
        ) { DatePicker(estado, dateFormatter = FormatoCalendario) }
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
    CampoTexto(
        valor,
        { t -> alCambiar(t.filter { it.isDigit() || it == ':' }.take(5)) },
        etiqueta,
        modifier,
        placeholder = "HH:MM",
        teclado = KeyboardType.Number,
        error = error,
        mono = true,
        final = {
            IconButton({ abierto = true }, Modifier.size(32.dp)) { Icon(Iconos.Posponer, contentDescription = "Elegir hora", Modifier.size(18.dp)) }
        },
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
        modifier.anilloFoco(MaterialTheme.shapes.extraSmall).clickable(role = Role.Checkbox) { alCambiar(!marcada) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(marcada, null)
        Text(texto, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Diálogo de formulario: título, descripción, contenido con desplazamiento y pie de botones. En compacto va a pantalla completa. */
@Composable
fun DialogoForm(
    titulo: String,
    alCerrar: () -> Unit,
    descripcion: String? = null,
    pie: @Composable RowScope.() -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    if (pe.expedita.ui.esCompacto()) {
        Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            pe.expedita.ui.tema.AparecerDialogo(Modifier.fillMaxSize()) {
            Surface(Modifier.fillMaxSize(), color = ExpeditaTema.colores.hoja) {
                Column(Modifier.fillMaxSize().systemBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(alCerrar, Modifier.heightIn(min = 48.dp)) { Text("Cerrar") }
                        Text(titulo, Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    HorizontalDivider(color = ExpeditaTema.colores.linea)
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (descripcion != null) {
                            Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        contenido()
                    }
                    HorizontalDivider(color = ExpeditaTema.colores.linea)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = pie,
                    )
                }
            }
            }
        }
        return
    }
    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        pe.expedita.ui.tema.AparecerDialogo {
        Surface(
            Modifier.padding(12.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = ExpeditaTema.colores.hoja,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleLarge)
                if (descripcion != null) {
                    Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = contenido,
                )
                HorizontalDivider(color = ExpeditaTema.colores.linea)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically, content = pie)
            }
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
            CampoTexto(q, { q = it }, "Expediente", Modifier.fillMaxWidth(), placeholder = "Busca por código (LA-04), número o cliente", error = error)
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

// ---------------------------------------------------------------------------------------------
// Campos del design system: alto 44 dp, fondo Hoja, borde Borde de control, foco 1.5 dp Sello, etiqueta arriba 13 sp/500.
// ---------------------------------------------------------------------------------------------

/** Etiqueta arriba, el campo y debajo el error (Lacre) o la ayuda (Grafito). */
@Composable
fun EtiquetaCampo(etiqueta: String, modifier: Modifier = Modifier, error: String? = null, ayuda: String? = null, campo: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.textoCuerpo)
        campo()
        val pie = error ?: ayuda
        if (pie != null) {
            Text(pie, style = MaterialTheme.typography.bodySmall, color = if (error != null) ExpeditaTema.colores.lacre else ExpeditaTema.colores.grafito)
        }
    }
}

/** Marco de un campo: 44 dp de alto, radio 8, borde según estado (normal / foco / error). */
@Composable
fun CajaCampo(modifier: Modifier = Modifier, error: Boolean = false, enfocado: Boolean = false, contenido: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val x = ExpeditaTema.colores
    val borde = when {
        error -> BorderStroke(1.5.dp, x.lacre)
        enfocado -> BorderStroke(2.dp, x.sello)
        else -> BorderStroke(x.anchoBordeControl, x.bordeControl)
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = pe.expedita.ui.tema.altoCampo()).clip(MaterialTheme.shapes.small).background(x.hoja)
            .border(borde, MaterialTheme.shapes.small).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = contenido,
    )
}

/**
 * Error que se muestra: el que manda el formulario ([error]) o, si no hay, el de [validar] pero solo después de
 * que la persona salió del campo (no mientras escribe).
 */
@Composable
private fun errorAlSalir(enfocado: Boolean, valor: String, error: String?, validar: ((String) -> String?)?): String? {
    var estuvo by remember { mutableStateOf(false) }
    var tocado by remember { mutableStateOf(false) }
    LaunchedEffect(enfocado) { if (enfocado) estuvo = true else if (estuvo) tocado = true }
    return error ?: if (tocado && validar != null) validar(valor) else null
}

/**
 * Campo de texto de una línea con el estilo del design system. [mono] usa Geist Mono; [final] es un slot a la derecha.
 * [validar] se evalúa al salir del campo (mensaje en Lacre debajo, borde Lacre y `error` semántico).
 * [formato] recibe (texto, cursor) y devuelve el texto formateado con su cursor (p. ej. número de expediente).
 */
@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    ayuda: String? = null,
    teclado: KeyboardType = KeyboardType.Text,
    mono: Boolean = false,
    habilitado: Boolean = true,
    validar: ((String) -> String?)? = null,
    formato: ((String, Int) -> Pair<String, Int>)? = null,
    final: @Composable (() -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val estilo = (if (mono) ExpeditaTema.mono else MaterialTheme.typography.bodyMedium).copy(color = MaterialTheme.colorScheme.onSurface)
    val mensaje = errorAlSalir(enfocado, valor, error, validar)
    val marca: @Composable (@Composable () -> Unit) -> Unit = { interno ->
        Box(Modifier.heightIn(min = pe.expedita.ui.tema.altoCampo()), contentAlignment = Alignment.CenterStart) {
            if (valor.isEmpty() && placeholder != null) {
                Text(placeholder, style = estilo, color = ExpeditaTema.colores.grafito, maxLines = 1)
            }
            interno()
        }
    }
    val semantica = Modifier.semantics { if (mensaje != null) error(mensaje) }
    EtiquetaCampo(etiqueta, modifier, mensaje, ayuda) {
        CajaCampo(error = mensaje != null, enfocado = enfocado) {
            if (formato == null) {
                BasicTextField(
                    valor,
                    alCambiar,
                    Modifier.weight(1f).then(semantica),
                    enabled = habilitado,
                    singleLine = true,
                    textStyle = estilo,
                    cursorBrush = SolidColor(ExpeditaTema.colores.sello),
                    keyboardOptions = KeyboardOptions(keyboardType = teclado),
                    interactionSource = interaccion,
                    decorationBox = { interno -> marca(interno) },
                )
            } else {
                // Con formato hace falta controlar el cursor: se guarda un TextFieldValue y se resincroniza si el valor cambia desde fuera.
                var campo by remember { mutableStateOf(TextFieldValue(valor, TextRange(valor.length))) }
                if (campo.text != valor) campo = TextFieldValue(valor, TextRange(valor.length))
                BasicTextField(
                    campo,
                    { nuevo ->
                        val (texto, cursor) = formato(nuevo.text, nuevo.selection.end)
                        campo = if (texto == nuevo.text) nuevo else TextFieldValue(texto, TextRange(cursor))
                        if (texto != valor) alCambiar(texto)
                    },
                    Modifier.weight(1f).then(semantica),
                    enabled = habilitado,
                    singleLine = true,
                    textStyle = estilo,
                    cursorBrush = SolidColor(ExpeditaTema.colores.sello),
                    keyboardOptions = KeyboardOptions(keyboardType = teclado),
                    interactionSource = interaccion,
                    decorationBox = { interno -> marca(interno) },
                )
            }
            final?.invoke()
        }
    }
}

/** Campo de texto de varias líneas con el estilo del design system (1 dp Borde de control, foco Sello, radio 8, fondo Hoja). */
@Composable
fun CampoTextoLargo(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    minLineas: Int = 3,
    maxLineas: Int = 8,
    placeholder: String? = null,
    error: String? = null,
    ayuda: String? = null,
    mono: Boolean = false,
    habilitado: Boolean = true,
    validar: ((String) -> String?)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val mensaje = errorAlSalir(enfocado, valor, error, validar)
    val estilo = (if (mono) ExpeditaTema.mono else MaterialTheme.typography.bodyMedium).copy(color = MaterialTheme.colorScheme.onSurface)
    EtiquetaCampo(etiqueta, modifier.fillMaxWidth(), mensaje, ayuda) {
        CajaCampo(error = mensaje != null, enfocado = enfocado) {
            BasicTextField(
                valor,
                alCambiar,
                Modifier.weight(1f).semantics { if (mensaje != null) error(mensaje) },
                enabled = habilitado,
                minLines = minLineas,
                maxLines = maxOf(maxLineas, minLineas),
                textStyle = estilo,
                cursorBrush = SolidColor(ExpeditaTema.colores.sello),
                interactionSource = interaccion,
                decorationBox = { interno ->
                    Box(Modifier.heightIn(min = pe.expedita.ui.tema.altoCampo()).padding(vertical = 10.dp), contentAlignment = Alignment.TopStart) {
                        if (valor.isEmpty() && placeholder != null) Text(placeholder, style = estilo, color = ExpeditaTema.colores.grafito)
                        interno()
                    }
                },
            )
        }
    }
}

/** Chip de filtro: seleccionado = fondo Tinta y texto Papel; sin seleccionar = Hoja con Borde de control. 36 dp visibles, 40 dp táctiles. */
@Composable
fun ChipFiltro(texto: String, seleccionado: Boolean, alPulsar: () -> Unit, modifier: Modifier = Modifier, habilitado: Boolean = true) {
    val x = ExpeditaTema.colores
    Box(
        modifier.heightIn(min = pe.expedita.ui.componentes.altoControl()).clip(MaterialTheme.shapes.small).anilloFoco(MaterialTheme.shapes.small)
            .selectable(seleccionado, enabled = habilitado, role = Role.Tab, onClick = alPulsar),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.height(36.dp).clip(MaterialTheme.shapes.small)
                .background(if (seleccionado) x.tinta else x.hoja)
                .border(if (seleccionado) BorderStroke(1.dp, x.tinta) else BorderStroke(x.anchoBordeControl, x.bordeControl), MaterialTheme.shapes.small)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                texto,
                style = MaterialTheme.typography.labelLarge,
                color = if (seleccionado) x.papel else x.tinta,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

/** Campo de solo lectura con texto seleccionable en mono y un botón «Copiar» (p. ej. una URL de calendario). */
@Composable
fun CampoSoloLectura(valor: String, etiqueta: String, modifier: Modifier = Modifier, ayuda: String? = null, alCopiar: () -> Unit) {
    EtiquetaCampo(etiqueta, modifier.fillMaxWidth(), ayuda = ayuda) {
        CajaCampo {
            androidx.compose.foundation.text.selection.SelectionContainer(Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(valor, style = ExpeditaTema.mono.copy(color = MaterialTheme.colorScheme.onSurface), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            TextButton(alCopiar) { Text("Copiar") }
        }
    }
}
