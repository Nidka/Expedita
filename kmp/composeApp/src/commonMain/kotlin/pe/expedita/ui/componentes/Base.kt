package pe.expedita.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.Role
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.tema.Iconos
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.ui.fechaMuyCorta
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.presionable
import pe.expedita.ui.tema.anilloFoco
import pe.expedita.ui.tema.espacioFila
import pe.expedita.ui.tema.LocalPreferenciasAccesibilidad
import androidx.compose.ui.text.style.TextDecoration
import pe.expedita.ui.tema.tweenCorto
import androidx.compose.animation.animateContentSize
import pe.expedita.ui.tema.SimboloExpedita
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

/** Contenedor de página: ancho máximo centrado y márgenes. */
@Composable
fun Pagina(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = pe.expedita.ui.anchoMaximo()).fillMaxWidth().padding(horizontal = pe.expedita.ui.margenLateral())) { contenido() }
    }
}

/** Acción secundaria del encabezado: botón en pantallas anchas, ítem del menú «⋯» en compacto. */
data class AccionMenu(val texto: String, val alPulsar: () -> Unit, val icono: ImageVector? = null, val destructiva: Boolean = false)

/** Encabezado de pantalla: título, descripción y una acción principal a la derecha. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncabezadoPagina(
    titulo: String,
    descripcion: String? = null,
    modifier: Modifier = Modifier,
    acciones: @Composable (() -> Unit)? = null,
    /** Id del tema de ayuda: muestra «¿Cómo funciona?» junto a las acciones. */
    ayuda: String? = null,
    /** Línea pequeña en Grafito sobre el título (p. ej. la fecha de hoy). */
    fecha: String? = null,
    /** Acciones no principales: botones junto a [acciones] en pantallas anchas; en compacto van al menú «⋯». */
    accionesSecundarias: List<AccionMenu> = emptyList(),
) {
    val compacto = pe.expedita.ui.esCompacto()
    var menuAbierto by remember { mutableStateOf(false) }
    var ayudaAbierta by remember { mutableStateOf(false) }
    val navegar = pe.expedita.ui.LocalNavegar.current
    val textos: @Composable () -> Unit = {
        Column(
            if (compacto) Modifier.fillMaxWidth() else Modifier.widthIn(min = 240.dp, max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (fecha != null) Text(fecha, style = MaterialTheme.typography.bodyMedium, color = ExpeditaTema.colores.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(titulo, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (descripcion != null) {
                Text(descripcion, style = MaterialTheme.typography.bodyLarge, color = ExpeditaTema.colores.grafito)
            }
        }
    }
    val botones: @Composable () -> Unit = {
        acciones?.invoke()
        if (!compacto) {
            for (a in accionesSecundarias) {
                if (a.destructiva) BotonDestructivo(a.texto, a.alPulsar, icono = a.icono) else BotonContorno(a.texto, a.alPulsar, icono = a.icono)
            }
            if (ayuda != null) pe.expedita.ui.ayuda.BotonAyuda(ayuda, navegar)
        } else if (accionesSecundarias.isNotEmpty() || ayuda != null) {
            // En compacto solo queda visible la acción principal; el resto va al menú «⋯».
            Box {
                IconButton({ menuAbierto = true }, Modifier.size(48.dp)) { Icon(Iconos.Mas, contentDescription = "Más acciones") }
                DropdownMenu(menuAbierto, { menuAbierto = false }) {
                    for (a in accionesSecundarias) {
                        DropdownMenuItem(
                            text = { Text(a.texto, color = if (a.destructiva) ExpeditaTema.colores.lacre else Color.Unspecified) },
                            leadingIcon = a.icono?.let { ic -> { Icon(ic, contentDescription = null) } },
                            onClick = { menuAbierto = false; a.alPulsar() },
                        )
                    }
                    if (ayuda != null) DropdownMenuItem(text = { Text("¿Cómo funciona?") }, onClick = { menuAbierto = false; ayudaAbierta = true })
                }
            }
        }
    }
    if (ayudaAbierta && ayuda != null) pe.expedita.ui.ayuda.DialogoAyuda(ayuda, navegar) { ayudaAbierta = false }
    if (compacto) {
        // En celular las acciones bajan debajo del título y se acomodan en líneas si son varias (la primaria va primero).
        Column(modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            textos()
            if (acciones != null || ayuda != null || accionesSecundarias.isNotEmpty()) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) { botones() }
            }
        }
        return
    }
    FlowRow(
        modifier.fillMaxWidth().padding(top = 20.dp, bottom = 20.dp),
        // Título a la izquierda y acciones a la derecha; si no caben, las acciones bajan.
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        textos()
        if (acciones != null || ayuda != null || accionesSecundarias.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { botones() }
        }
    }
}
/** Sección con título, cantidad y una acción opcional (enlace a la derecha). */
@Composable
fun Seccion(
    titulo: String,
    modifier: Modifier = Modifier,
    cantidad: Int? = null,
    accion: @Composable (() -> Unit)? = null,
    contenido: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth().animateContentSize(tweenCorto()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            if (cantidad != null) {
                Text(
                    "  $cantidad",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.weight(1f))
            accion?.invoke()
        }
        contenido()
    }
}

/** Lista con borde sobre superficie blanca: sus filas se separan con línea fina. */
@Composable
fun Lista(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
    ) { Column { contenido() } }
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, ExpeditaTema.colores.linea),
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { contenido() } }
}

@Composable
fun Separador() = HorizontalDivider(color = ExpeditaTema.colores.separador)

@Composable
private fun colorFranja(s: Severidad): Color = when (s) {
    Severidad.VENCIDO -> MaterialTheme.colorScheme.error
    Severidad.URGENTE -> ExpeditaTema.colores.advertencia
    Severidad.PROXIMO -> MaterialTheme.colorScheme.primary
    Severidad.INFO -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
}

/**
 * Fila de lista: franja de estado a la izquierda, título y subtítulo, y a la derecha un [fin] (cuándo vence)
 * y las acciones rápidas.
 */
@Composable
fun Fila(
    titulo: String,
    modifier: Modifier = Modifier,
    estado: Severidad? = null,
    subtitulo: String? = null,
    detalle: @Composable (() -> Unit)? = null,
    fin: @Composable (() -> Unit)? = null,
    rapidas: @Composable (() -> Unit)? = null,
    alPulsar: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
                        .then(if (alPulsar != null) Modifier.anilloFoco(MaterialTheme.shapes.small).presionable().clickable(onClick = alPulsar) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).padding(horizontal = 16.dp, vertical = espacioFila(12.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (estado != null) Box(Modifier.size(8.dp).clip(CircleShape).background(colorFranja(estado)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitulo != null) {
                    Text(
                        subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpeditaTema.colores.grafito,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                detalle?.invoke()
            }
            fin?.invoke()
            rapidas?.invoke()
        }
    }
    Separador()
}

/** Insignia de estado: punto de 8 dp + palabra, siempre con texto, nunca solo color. */
@Composable
fun Insignia(severidad: Severidad, texto: String? = null, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    val (tipo, predeterminado) = when (severidad) {
        Severidad.VENCIDO -> TipoPlazo.VENCIDO to "Vencido"
        Severidad.URGENTE -> TipoPlazo.HOY to "Urgente"
        Severidad.PROXIMO -> TipoPlazo.PROXIMO to "Próximo"
        Severidad.INFO -> TipoPlazo.PROXIMO to "Info"
    }
    EstadoPlazo(tipo, texto ?: predeterminado, modifier)
}


/** Cuándo vence: «Vence hoy», «En 3 días hábiles», «Venció hace 2 días hábiles» y la fecha. */
@Composable
fun Vence(fecha: LocalDate, hoy: LocalDate, habiles: Int, modifier: Modifier = Modifier) {
    val naturales = diferenciaDias(hoy, fecha)
    val sev = if (naturales < 0) Severidad.VENCIDO else if (habiles <= 3) Severidad.URGENTE else Severidad.PROXIMO
    val n = kotlin.math.abs(habiles)
    val texto = when {
        naturales < 0 -> "Venció hace ${if (n == 0) 1 else n} ${if (n == 1) "día hábil" else "días hábiles"}"
        naturales == 0 -> "Vence hoy"
        naturales == 1 -> "Vence mañana"
        else -> "En $n ${if (n == 1) "día hábil" else "días hábiles"}"
    }
    val color = when (sev) {
        Severidad.VENCIDO -> MaterialTheme.colorScheme.error
        Severidad.URGENTE -> ExpeditaTema.colores.advertenciaTexto
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(modifier, horizontalAlignment = Alignment.End) {
        Text(texto, color = color, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.End)
        Text(fechaMuyCorta(fecha), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Texto en monoespaciada (números de expediente). */
/** Texto en Geist Mono (números de expediente, horas). */
@Composable
fun Mono(texto: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, maxLines: Int = 1) {
    Text(texto, modifier, color = color, style = ExpeditaTema.mono.copy(fontSize = 13.sp), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}


/** Código corto del expediente en una pastilla. */
@Composable
fun Codigo(texto: String) {
    Text(
        texto,
        Modifier.clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 6.dp, vertical = 1.dp),
        style = ExpeditaTema.mono.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        maxLines = 1,
    )
}

/** Selector de una lista corta de opciones (el `<select>` de la web). */
@Composable
fun <T> Selector(
    etiqueta: String,
    valor: T,
    opciones: List<T>,
    texto: (T) -> String,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    alElegir: (T) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { abierto = true },
            enabled = habilitado,
            modifier = Modifier.fillMaxWidth().heightIn(min = pe.expedita.ui.tema.altoCampo()),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(ExpeditaTema.colores.anchoBordeControl, ExpeditaTema.colores.bordeControl),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = ExpeditaTema.colores.hoja),
        ) {
            Column(Modifier.weight(1f)) {
                Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(texto(valor), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(pe.expedita.ui.tema.Iconos.Abajo, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(abierto, onDismissRequest = { abierto = false }) {
            for (o in opciones) {
                DropdownMenuItem(text = { Text(texto(o)) }, onClick = { abierto = false; alElegir(o) })
            }
        }
    }
}

@Composable
fun BotonIcono(icono: ImageVector, descripcion: String, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(alPulsar, modifier.anilloFoco(CircleShape)) { Icon(icono, contentDescription = descripcion) }
}

@Composable
fun Cargando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SimboloExpedita(Modifier.height(40.dp), color = ExpeditaTema.colores.grafito)
            Text("Abriendo tu estudio…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Botones del design system: radio 8, alto 40 dp (escritorio) / 48 dp (celular). Uno solo principal por pantalla.
// ---------------------------------------------------------------------------------------------

/** Alto táctil: 48 dp en compacto (o con «Objetivos grandes»), 40 dp en el resto. */
@Composable
fun altoControl() = if (pe.expedita.ui.esCompacto() || LocalPreferenciasAccesibilidad.current.objetivosGrandes) 48.dp else 40.dp

@Composable
private fun ContenidoBoton(icono: ImageVector?, texto: String, enlace: Boolean = false) {
    if (icono != null) {
        Icon(icono, contentDescription = null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
    }
    val subrayar = enlace && LocalPreferenciasAccesibilidad.current.subrayarEnlaces
    Text(texto, style = MaterialTheme.typography.labelLarge, maxLines = 1, textDecoration = if (subrayar) TextDecoration.Underline else null)
}

/** Botón principal: fondo Tinta, texto Papel. */
@Composable
fun BotonPrimario(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier, icono: ImageVector? = null, habilitado: Boolean = true) {
    Button(
        alPulsar,
        modifier.heightIn(min = altoControl()).anilloFoco(MaterialTheme.shapes.small).presionable(),
        enabled = habilitado,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(containerColor = ExpeditaTema.colores.tinta, contentColor = ExpeditaTema.colores.papel),
        elevation = null,
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) { ContenidoBoton(icono, texto) }
}

/** Botón contorno: fondo Hoja, borde 1 dp Borde de control, texto Tinta. */
@Composable
fun BotonContorno(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier, icono: ImageVector? = null, habilitado: Boolean = true) {
    OutlinedButton(
        alPulsar,
        modifier.heightIn(min = altoControl()).anilloFoco(MaterialTheme.shapes.small).presionable(),
        enabled = habilitado,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ExpeditaTema.colores.hoja, contentColor = ExpeditaTema.colores.tinta),
        border = BorderStroke(ExpeditaTema.colores.anchoBordeControl, ExpeditaTema.colores.bordeControl),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) { ContenidoBoton(icono, texto) }
}

/** Botón de texto: texto Sello. */
@Composable
fun BotonTexto(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier, icono: ImageVector? = null, habilitado: Boolean = true) {
    TextButton(
        alPulsar,
        modifier.heightIn(min = altoControl()).anilloFoco(MaterialTheme.shapes.small).presionable(),
        enabled = habilitado,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(contentColor = ExpeditaTema.colores.sello),
    ) { ContenidoBoton(icono, texto, enlace = true) }
}

/** Botón destructivo: contorno con texto Lacre. */
@Composable
fun BotonDestructivo(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier, icono: ImageVector? = null, habilitado: Boolean = true) {
    OutlinedButton(
        alPulsar,
        modifier.heightIn(min = altoControl()).anilloFoco(MaterialTheme.shapes.small).presionable(),
        enabled = habilitado,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ExpeditaTema.colores.hoja, contentColor = ExpeditaTema.colores.lacre),
        border = BorderStroke(ExpeditaTema.colores.anchoBordeControl, ExpeditaTema.colores.bordeControl),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) { ContenidoBoton(icono, texto) }
}

// ---------------------------------------------------------------------------------------------
// Plazos
// ---------------------------------------------------------------------------------------------

/** Variantes del estado de un plazo. */
enum class TipoPlazo { VENCIDO, HOY, PROXIMO, CUMPLIDO }

/**
 * Estado de plazo: punto de 8 dp + palabra del mismo color. «Próximo» es un aro de 1.5 dp sin relleno.
 * [texto] es la frase completa («Vencido ayer», «Vence hoy», «Lun 7 · faltan 2 días hábiles»).
 */
@Composable
fun EstadoPlazo(tipo: TipoPlazo, texto: String, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    val colorTexto = when (tipo) {
        TipoPlazo.VENCIDO -> x.lacre
        TipoPlazo.HOY -> x.ambarTexto
        TipoPlazo.PROXIMO -> x.textoCuerpo
        TipoPlazo.CUMPLIDO -> x.musgo
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val punto = Modifier.size(8.dp).clip(CircleShape)
        when (tipo) {
            TipoPlazo.VENCIDO -> Box(punto.background(x.lacre))
            TipoPlazo.HOY -> Box(punto.background(x.ambarPunto))
            TipoPlazo.PROXIMO -> Box(punto.border(1.5.dp, x.textoCuerpo, CircleShape))
            TipoPlazo.CUMPLIDO -> Box(punto.background(x.musgo))
        }
        Text(texto, color = colorTexto, style = MaterialTheme.typography.labelLarge, maxLines = 2)
    }
}

/** Acciones visibles de un plazo: «Hecho» (con check) y «Posponer». */
@Composable
fun AccionesPlazo(alHecho: () -> Unit, alPosponer: () -> Unit, modifier: Modifier = Modifier, anchas: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BotonContorno("Hecho", alHecho, if (anchas) Modifier.weight(1f) else Modifier, icono = Iconos.Check)
        BotonContorno("Posponer", alPosponer, if (anchas) Modifier.weight(1f) else Modifier)
    }
}

/**
 * Fila de plazo. Escritorio: estado (≈150 dp) | título 16 sp/500 + línea secundaria (expediente en Mono · juzgado, Grafito) | [acciones].
 * Celular ([compacta]): tarjeta Hoja con borde y las acciones a lo ancho.
 */
@Composable
fun FilaPlazo(
    tipo: TipoPlazo,
    textoEstado: String,
    titulo: String,
    modifier: Modifier = Modifier,
    expediente: String? = null,
    juzgado: String? = null,
    compacta: Boolean = pe.expedita.ui.esCompacto(),
    alPulsar: (() -> Unit)? = null,
    acciones: @Composable (() -> Unit)? = null,
    /** H y P sobre la fila con foco (solo atajos de teclado; los botones siguen siendo lo principal). */
    alHecho: (() -> Unit)? = null,
    alPosponer: (() -> Unit)? = null,
    /** Punto Sello de «nuevo» junto al estado. */
    nuevo: Boolean = false,
) {
    val x = ExpeditaTema.colores
    // Sin clic propio la fila no sería enfocable y H/P nunca llegarían: se la hace focusable explícitamente.
    val conTeclas = alHecho != null || alPosponer != null
    val modifierTeclas = if (!conTeclas) modifier else modifier.onKeyEvent { ev ->
        if (ev.type != androidx.compose.ui.input.key.KeyEventType.KeyDown || ev.isCtrlPressed || ev.isMetaPressed || ev.isAltPressed) false
        else when (ev.key) {
            androidx.compose.ui.input.key.Key.H -> if (alHecho != null) { alHecho(); true } else false
            androidx.compose.ui.input.key.Key.P -> if (alPosponer != null) { alPosponer(); true } else false
            else -> false
        }
    }.then(if (alPulsar == null && conTeclas) Modifier.anilloFoco(MaterialTheme.shapes.small).focusable() else Modifier)
    // (arriba) el focusable va después de onKeyEvent: así el evento sube hasta él.
    val estadoUi: @Composable (Modifier) -> Unit = { m ->
        if (nuevo) Row(m, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EstadoPlazo(tipo, textoEstado, Modifier.weight(1f, fill = false))
            PuntoNuevo()
        } else EstadoPlazo(tipo, textoEstado, m)
    }
    val tituloUi: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (expediente != null || juzgado != null) {
                // Una sola línea: el expediente en Mono y el juzgado detrás; si no cabe, se corta al final.
                val mono = ExpeditaTema.mono
                val linea = androidx.compose.ui.text.buildAnnotatedString {
                    if (expediente != null) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontFamily = mono.fontFamily, fontSize = 13.sp))
                        append(expediente)
                        pop()
                    }
                    if (expediente != null && juzgado != null) append("  ·  ")
                    if (juzgado != null) append(juzgado)
                }
                Text(linea, style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val clic = if (alPulsar != null) Modifier.anilloFoco(MaterialTheme.shapes.small).presionable().clickable(role = Role.Button, onClick = alPulsar) else Modifier
    if (compacta) {
        Column(
            modifierTeclas.fillMaxWidth().clip(MaterialTheme.shapes.large).background(x.hoja).border(1.dp, x.linea, MaterialTheme.shapes.large).then(clic).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            estadoUi(Modifier)
            tituloUi()
            acciones?.invoke()
        }
    } else {
        // La fila decide según el ancho que realmente tiene (una columna angosta en escritorio
        // no debe aplastar el título): con menos de 760 dp, las acciones bajan a su propia línea.
        androidx.compose.foundation.layout.BoxWithConstraints(modifierTeclas.fillMaxWidth()) {
            if (maxWidth >= 760.dp) {
                Row(
                    Modifier.fillMaxWidth().then(clic).padding(horizontal = 16.dp, vertical = espacioFila(12.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    estadoUi(Modifier.width(140.dp))
                    Box(Modifier.weight(1f)) { tituloUi() }
                    acciones?.invoke()
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().then(clic).padding(horizontal = 16.dp, vertical = espacioFila(12.dp)),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    estadoUi(Modifier)
                    tituloUi()
                    if (acciones != null) Row(Modifier.align(Alignment.End)) { acciones() }
                }
            }
        }
        Separador()
    }
}

/** Captura rápida: barra de 52 dp (Hoja con borde), ícono +, texto guía y el atajo `Ctrl K` en Mono (solo en escritorio). */
@Composable
fun CapturaRapida(
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    texto: String = "Pega una notificación o escribe lo que hiciste…",
) {
    val x = ExpeditaTema.colores
    Row(
        modifier.fillMaxWidth().height(52.dp).clip(MaterialTheme.shapes.large).background(x.hoja)
            .border(1.dp, x.linea, MaterialTheme.shapes.large)
            .anilloFoco(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = alPulsar)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Iconos.Registrar, contentDescription = null, tint = x.grafito, modifier = Modifier.size(20.dp))
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = x.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (LocalAnchoAmplio.current) {
            Text(
                "/  ·  Ctrl K",
                Modifier.clip(RoundedCornerShape(6.dp)).border(1.dp, x.linea, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                style = ExpeditaTema.mono.copy(fontSize = 12.sp),
                color = x.grafito,
            )
        }
    }
}
