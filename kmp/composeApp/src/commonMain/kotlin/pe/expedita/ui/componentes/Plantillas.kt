package pe.expedita.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.expedita.ui.ClaseAncho
import pe.expedita.ui.LocalClaseAncho
import pe.expedita.ui.esCompacto
import pe.expedita.ui.fase2b.Pestanas
import pe.expedita.ui.margenLateral
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.anilloFoco
import pe.expedita.ui.tema.Iconos
import pe.expedita.ui.tema.entradaPanel
import pe.expedita.ui.tema.presionable
import pe.expedita.ui.tema.reducirMovimiento
import pe.expedita.ui.tema.salidaPanel
import pe.expedita.ui.tema.tweenCorto

// =============================================================================================
// Estados del contenido (cargando / vacío / error / listo)
// =============================================================================================

/** Acción con texto, ícono opcional y qué hacer al pulsarla (botón principal, FAB, acción de un estado vacío). */
data class AccionPrincipal(val texto: String, val alPulsar: () -> Unit, val icono: ImageVector? = null)

/** Estado del contenido de una pantalla: se pinta en el lugar de la lista o el bloque. */
sealed interface EstadoContenido {
    /** Mostrando filas fantasma. */
    data object Cargando : EstadoContenido

    /** Sin datos: ícono de línea, frase serif, línea en Grafito y una acción opcional. */
    data class Vacio(val titulo: String, val detalle: String? = null, val accion: AccionPrincipal? = null, val icono: ImageVector = Iconos.Expedientes) : EstadoContenido

    /** Falló la carga: qué pasó y «Reintentar». */
    data class Error(val mensaje: String, val alReintentar: () -> Unit) : EstadoContenido

    /** Hay datos que mostrar. */
    data object Listo : EstadoContenido
}

/**
 * Pinta [estado] en su lugar: filas fantasma, estado vacío o error; con [EstadoContenido.Listo] llama a [listo].
 * Para pantallas que no usan [PlantillaLista].
 */
@Composable
fun ContenidoConEstado(estado: EstadoContenido, modifier: Modifier = Modifier, filasFantasma: Int = 6, listo: @Composable () -> Unit) {
    // El esqueleto solo aparece si la carga pasa de 150 ms; entre estados hay un fundido de 200 ms.
    val mostrar = rememberMostrarCarga(estado == EstadoContenido.Cargando)
    androidx.compose.animation.Crossfade(estado::class, modifier, animationSpec = tween(200), label = "estado-contenido") {
        when (estado) {
            EstadoContenido.Cargando -> if (mostrar) EsqueletoLista(filasFantasma) else androidx.compose.foundation.layout.Spacer(Modifier.fillMaxWidth())
            is EstadoContenido.Vacio -> EstadoVacio(
                estado.titulo,
                Modifier,
                estado.icono,
                estado.detalle,
                estado.accion?.let { a -> { BotonContorno(a.texto, a.alPulsar, icono = a.icono) } },
            )
            is EstadoContenido.Error -> EstadoError(estado.mensaje, estado.alReintentar, Modifier)
            EstadoContenido.Listo -> listo()
        }
    }
}

/**
 * Filas fantasma mientras carga: [cantidad] filas del mismo alto que las reales (64 dp) con un brillo suave de 1.4 s.
 * Si el sistema pide reducir el movimiento, quedan estáticas.
 */
@Composable
fun FilasFantasma(cantidad: Int, modifier: Modifier = Modifier) = EsqueletoLista(cantidad, modifier)

/**
 * Estado vacío: ícono de línea de 32 dp en Grafito, [titulo] en serif, [detalle] en Grafito y una [accion] opcional.
 * Sin ilustraciones.
 */
@Composable
fun EstadoVacio(
    titulo: String,
    modifier: Modifier = Modifier,
    icono: ImageVector = Iconos.Expedientes,
    detalle: String? = null,
    accion: @Composable (() -> Unit)? = null,
) {
    val x = ExpeditaTema.colores
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icono, contentDescription = null, Modifier.size(32.dp), tint = x.grafito)
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (detalle != null) {
            Text(detalle, Modifier.widthIn(max = 420.dp), style = MaterialTheme.typography.bodyMedium, color = x.grafito, textAlign = TextAlign.Center)
        }
        if (accion != null) {
            Spacer(Modifier.height(4.dp))
            accion()
        }
    }
}

/** Estado de error: ícono en Lacre, qué pasó y el botón «Reintentar». */
@Composable
fun EstadoError(mensaje: String, alReintentar: () -> Unit, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Iconos.Alerta, contentDescription = null, Modifier.size(32.dp), tint = x.lacre)
        Text(mensaje, Modifier.widthIn(max = 420.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        BotonContorno("Reintentar", alReintentar)
    }
}

// =============================================================================================
// 1. Tablero
// =============================================================================================

/**
 * Plantilla «Tablero» (Hoy, Panel, Reportes): [encabezado] y [captura] arriba; luego [principal] y, a su lado
 * (300 dp, desde AMPLIO) o debajo, [contexto]. [pie] va al final a todo el ancho. Incluye margen lateral y ancho máximo.
 */
@Composable
fun PlantillaTablero(
    encabezado: @Composable () -> Unit,
    captura: @Composable () -> Unit,
    principal: @Composable ColumnScope.() -> Unit,
    contexto: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    pie: @Composable () -> Unit = {},
) {
    val dosColumnas = LocalClaseAncho.current >= ClaseAncho.AMPLIO
    Pagina(modifier) {
        Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            encabezado()
            captura()
            if (dosColumnas) {
                Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(32.dp), content = principal)
                    Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(32.dp), content = contexto)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    principal()
                    contexto()
                }
            }
            pie()
        }
    }
}

// =============================================================================================
// 2. Lista con detalle
// =============================================================================================

/** Botón flotante extendido de 56 dp en Tinta, para la acción principal en celular. */
@Composable
fun BotonFlotante(accion: AccionPrincipal, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    Row(
        modifier.height(56.dp).presionable().clip(MaterialTheme.shapes.extraLarge).background(x.tinta)
            .anilloFoco(MaterialTheme.shapes.extraLarge).clickable(role = Role.Button, onClick = accion.alPulsar).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (accion.icono != null) Icon(accion.icono, contentDescription = null, Modifier.size(20.dp), tint = x.papel)
        Text(accion.texto, style = MaterialTheme.typography.labelLarge, color = x.papel, maxLines = 1)
    }
}

/**
 * Plantilla «Lista con detalle» (Expedientes, Bandeja, Escritos, Visitas): título + [cantidad], [accionPrincipal]
 * (en compacto, botón flotante abajo a la derecha), [herramientas] (buscar, chips, orden), la lista según [estado]
 * y, desde MUY_AMPLIO, el panel [detalle] de 420 dp a la derecha con una línea divisoria.
 */
@Composable
fun PlantillaLista(
    titulo: String,
    cantidad: Int?,
    accionPrincipal: AccionPrincipal?,
    herramientas: @Composable () -> Unit,
    estado: EstadoContenido,
    contenido: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
    detalle: (@Composable () -> Unit)? = null,
    /** Estado de la lista, para quien necesita desplazarla (navegación con teclado). */
    estadoLista: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
) {
    val clase = LocalClaseAncho.current
    val compacto = clase == ClaseAncho.COMPACTO
    val conPanel = clase == ClaseAncho.MUY_AMPLIO && detalle != null
    val x = ExpeditaTema.colores
    Box(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = margenLateral())) {
                Row(Modifier.fillMaxWidth().padding(top = if (compacto) 16.dp else 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(titulo, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (cantidad != null) Text(cantidad.toString(), Modifier.padding(bottom = 4.dp), style = ExpeditaTema.mono, color = x.grafito)
                    }
                    if (accionPrincipal != null && !compacto) {
                        BotonPrimario(accionPrincipal.texto, accionPrincipal.alPulsar, icono = accionPrincipal.icono)
                    }
                }
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { herramientas() }
                androidx.compose.animation.Crossfade(estado == EstadoContenido.Listo, Modifier.fillMaxSize(), animationSpec = tween(200), label = "lista-estado") { listo ->
                    if (listo) LazyColumn(Modifier.fillMaxSize(), state = estadoLista, contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = if (compacto) 88.dp else 24.dp), content = contenido)
                    else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        ContenidoConEstado(estado) { }
                    }
                }
            }
            if (conPanel) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(x.linea))
                Box(Modifier.width(420.dp).fillMaxHeight()) { detalle?.invoke() }
            }
        }
        if (compacto && accionPrincipal != null) {
            BotonFlotante(accionPrincipal, Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }
}

// =============================================================================================
// 3. Detalle
// =============================================================================================

@Composable
private fun MenuMas(acciones: List<AccionMenu>, modifier: Modifier = Modifier) {
    if (acciones.isEmpty()) return
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton({ abierto = true }, Modifier.size(altoControl())) { Icon(Iconos.Mas, contentDescription = "Más acciones") }
        DropdownMenu(abierto, { abierto = false }) {
            for (a in acciones) {
                DropdownMenuItem(
                    text = { Text(a.texto, color = if (a.destructiva) ExpeditaTema.colores.lacre else Color.Unspecified) },
                    leadingIcon = a.icono?.let { ic -> { Icon(ic, contentDescription = null) } },
                    onClick = { abierto = false; a.alPulsar() },
                )
            }
        }
    }
}

/**
 * Plantilla «Detalle» (Ficha, Audiencia, Avance): ruta de regreso ([ruta] + [titulo]), [identidad] (número en Mono y
 * estado), [accionPrincipal] con el menú «⋯» ([accionesSecundarias]), [pestanas] y el [contenido]. Desde AMPLIO los
 * [datosClave] van en una columna de 300 dp; en MEDIO, arriba del contenido; en compacto, en una franja plegable y la
 * acción principal en una barra fija abajo, con flecha atrás arriba.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlantillaDetalle(
    ruta: List<Pair<String, () -> Unit>>,
    titulo: String,
    identidad: @Composable () -> Unit,
    accionPrincipal: AccionPrincipal?,
    accionesSecundarias: List<AccionMenu>,
    pestanas: List<String>,
    pestanaActual: String,
    alCambiarPestana: (String) -> Unit,
    datosClave: @Composable ColumnScope.() -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val clase = LocalClaseAncho.current
    val x = ExpeditaTema.colores
    if (clase == ClaseAncho.COMPACTO) {
        var datosAbiertos by remember { mutableStateOf(false) }
        Column(modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val atras = ruta.lastOrNull()
                IconButton({ atras?.second?.invoke() }, Modifier.size(48.dp), enabled = atras != null) { Icon(Iconos.Izquierda, contentDescription = "Volver") }
                Text(atras?.first ?: "", style = MaterialTheme.typography.labelLarge, color = x.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = margenLateral())) {
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(titulo, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    identidad()
                }
                Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).border(1.dp, x.linea, MaterialTheme.shapes.large).background(x.hoja).animateContentSize(tweenCorto())) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { datosAbiertos = !datosAbiertos }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Datos clave", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        val giro by androidx.compose.animation.core.animateFloatAsState(if (datosAbiertos) 180f else 0f, pe.expedita.ui.tema.tweenCorto(), label = "giro")
                        Icon(Iconos.Abajo, contentDescription = null, Modifier.graphicsLayer { rotationZ = giro }, tint = x.grafito)
                    }
                    if (datosAbiertos) {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = datosClave)
                    }
                }
                if (pestanas.isNotEmpty()) {
                    Box(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState())) {
                        Pestanas(pestanas, pestanaActual, { it }, alCambiarPestana)
                    }
                    HorizontalDivider(color = x.linea)
                }
                Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = contenido)
            }
            if (accionPrincipal != null || accionesSecundarias.isNotEmpty()) {
                HorizontalDivider(color = x.linea)
                Row(
                    Modifier.fillMaxWidth().background(x.hoja).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (accionPrincipal != null) BotonPrimario(accionPrincipal.texto, accionPrincipal.alPulsar, Modifier.weight(1f), icono = accionPrincipal.icono)
                    else Spacer(Modifier.weight(1f))
                    MenuMas(accionesSecundarias)
                }
            }
        }
        return
    }
    val dosColumnas = clase >= ClaseAncho.AMPLIO
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = margenLateral()).padding(bottom = 32.dp)) {
        FlowRow(Modifier.padding(top = 16.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            for ((texto, alPulsar) in ruta) {
                Text(
                    texto,
                    Modifier.clip(MaterialTheme.shapes.extraSmall).clickable(role = Role.Button, onClick = alPulsar).padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = x.sello,
                )
                Text("  /  ", style = MaterialTheme.typography.bodyMedium, color = x.grafito)
            }
            Text(titulo, style = MaterialTheme.typography.bodyMedium, color = x.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(titulo, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                identidad()
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (accionPrincipal != null) BotonPrimario(accionPrincipal.texto, accionPrincipal.alPulsar, icono = accionPrincipal.icono)
                MenuMas(accionesSecundarias)
            }
        }
        if (pestanas.isNotEmpty()) {
            Pestanas(pestanas, pestanaActual, { it }, alCambiarPestana)
            HorizontalDivider(color = x.linea)
        }
        Spacer(Modifier.height(20.dp))
        if (dosColumnas) {
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp), content = contenido)
                Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = datosClave)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).border(1.dp, x.linea, MaterialTheme.shapes.large).background(x.hoja).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = datosClave,
                )
                Column(verticalArrangement = Arrangement.spacedBy(20.dp), content = contenido)
            }
        }
    }
}

// =============================================================================================
// 4. Formulario
// =============================================================================================

/**
 * Plantilla «Formulario»: desde MEDIO, panel lateral derecho de 480 dp sobre un velo Tinta al 12 % (entra desde la
 * derecha en 280 ms; Esc, el velo y «Cancelar» lo cierran); en compacto, pantalla completa con «Cerrar» arriba.
 * Barra fija abajo con «Cancelar» y [guardarTexto] (deshabilitado si [guardarHabilitado] es falso).
 * No hace nada si [abierto] es falso. [alCerrar] se llama cuando termina la animación de salida.
 */
@Composable
fun PanelFormulario(
    abierto: Boolean,
    titulo: String,
    alCerrar: () -> Unit,
    guardarTexto: String = "Guardar",
    guardarHabilitado: Boolean = true,
    alGuardar: () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    if (!abierto) return
    val compacto = esCompacto()
    val reducido = reducirMovimiento()
    val x = ExpeditaTema.colores
    val estado = remember { MutableTransitionState(false).apply { targetState = true } }
    val cerrar = { estado.targetState = false }
    // Cuando termina la animación de salida, avisa a quien lo abrió.
    LaunchedEffect(estado.currentState, estado.targetState) {
        if (!estado.currentState && !estado.targetState) alCerrar()
    }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    Dialog(onDismissRequest = { cerrar() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize()
                .onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) { cerrar(); true } else false }
                .focusRequester(foco)
                .background(x.tinta.copy(alpha = 0.12f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { cerrar() },
            contentAlignment = Alignment.CenterEnd,
        ) {
            AnimatedVisibility(estado, Modifier.align(Alignment.CenterEnd), enter = entradaPanel(reducido), exit = salidaPanel(reducido)) {
                Surface(
                    (if (compacto) Modifier.fillMaxSize() else Modifier.width(480.dp).fillMaxHeight())
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                    color = x.hoja,
                    border = if (compacto) null else BorderStroke(1.dp, x.linea),
                ) {
                    Column(Modifier.fillMaxSize().systemBarsPadding()) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = if (compacto) 4.dp else 24.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (compacto) BotonTexto("Cerrar", { cerrar() })
                            Text(titulo, Modifier.weight(1f).padding(horizontal = if (compacto) 8.dp else 0.dp), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (!compacto) BotonTexto("Cerrar", { cerrar() })
                        }
                        HorizontalDivider(color = x.linea)
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = if (compacto) 16.dp else 24.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            content = contenido,
                        )
                        HorizontalDivider(color = x.linea)
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = if (compacto) 16.dp else 24.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, if (compacto) Alignment.CenterHorizontally else Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BotonContorno("Cancelar", { cerrar() }, if (compacto) Modifier.weight(1f) else Modifier)
                            BotonPrimario(guardarTexto, alGuardar, if (compacto) Modifier.weight(1f) else Modifier, habilitado = guardarHabilitado)
                        }
                    }
                }
            }
        }
    }
}

/** Campos cortos en pares: lado a lado (mismo ancho) desde MEDIO y apilados en compacto. */
@Composable
fun FilaCampos(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val juntos = LocalClaseAncho.current != ClaseAncho.COMPACTO
    Layout(contenido, modifier.fillMaxWidth()) { medibles, c ->
        val hueco = 16.dp.roundToPx()
        if (juntos && medibles.isNotEmpty()) {
            val n = medibles.size
            val ancho = ((c.maxWidth - hueco * (n - 1)) / n).coerceAtLeast(0)
            val colocables = medibles.map { it.measure(Constraints(ancho, ancho, 0, c.maxHeight)) }
            val alto = colocables.maxOf { it.height }
            layout(c.maxWidth, alto) { colocables.forEachIndexed { i, p -> p.placeRelative(i * (ancho + hueco), 0) } }
        } else {
            val vertical = 14.dp.roundToPx()
            val colocables = medibles.map { it.measure(Constraints(c.maxWidth, c.maxWidth, 0, c.maxHeight)) }
            val alto = colocables.sumOf { it.height } + vertical * (colocables.size - 1).coerceAtLeast(0)
            layout(c.maxWidth, alto) {
                var y = 0
                for (p in colocables) { p.placeRelative(0, y); y += p.height + vertical }
            }
        }
    }
}

// =============================================================================================
// 5. Calendario
// =============================================================================================

/** Vistas del calendario. En compacto siempre se usa [LISTA]. */
enum class VistaCalendario(val texto: String) { SEMANA("Semana"), MES("Mes"), LISTA("Lista") }

/** Vista que realmente se muestra: en compacto siempre la lista agrupada por día. */
@Composable
fun vistaEfectiva(vista: VistaCalendario): VistaCalendario = if (esCompacto()) VistaCalendario.LISTA else vista

/**
 * Plantilla «Calendario» (Agenda, Ronda, Visitas planificadas): [titulo] con el [rango], navegación ← Hoy →,
 * selector Semana/Mes/Lista (oculto en compacto), [accion], el [contenido] (recibe la [vistaEfectiva]) y la [leyenda].
 */
@Composable
fun PlantillaCalendario(
    titulo: String,
    rango: String,
    alAnterior: () -> Unit,
    alHoy: () -> Unit,
    alSiguiente: () -> Unit,
    vista: VistaCalendario,
    alCambiarVista: (VistaCalendario) -> Unit,
    accion: AccionPrincipal?,
    leyenda: @Composable () -> Unit,
    contenido: @Composable (VistaCalendario) -> Unit,
    modifier: Modifier = Modifier,
) {
    val efectiva = vistaEfectiva(vista)
    val compacto = esCompacto()
    val x = ExpeditaTema.colores
    Pagina(modifier) {
        Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(titulo, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(rango, style = MaterialTheme.typography.bodyMedium, color = x.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (accion != null) BotonPrimario(accion.texto, accion.alPulsar, icono = accion.icono)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(alAnterior, Modifier.size(altoControl())) { Icon(Iconos.Izquierda, contentDescription = "Anterior") }
                BotonContorno("Hoy", alHoy)
                IconButton(alSiguiente, Modifier.size(altoControl())) { Icon(Iconos.Derecha, contentDescription = "Siguiente") }
                Spacer(Modifier.weight(1f))
                if (!compacto) {
                    for (v in VistaCalendario.entries) ChipFiltro(v.texto, v == efectiva, { alCambiarVista(v) })
                }
            }
            contenido(efectiva)
            leyenda()
        }
    }
}

// =============================================================================================
// 6. Ajustes
// =============================================================================================

/**
 * Plantilla «Ajustes»: índice de [secciones] a la izquierda (220 dp) desde MEDIO con el [contenido] de la sección
 * [actual] al lado; en compacto, primero la lista de secciones y, al elegir una, la sección con flecha atrás.
 * [alElegir] se llama con el nombre de la sección elegida.
 */
@Composable
fun PlantillaAjustes(
    secciones: List<String>,
    actual: String,
    alElegir: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Título de la pantalla (arriba del índice). */
    titulo: String = "Ajustes",
    /** En compacto, abre directamente la sección [actual] en vez de la lista. */
    abiertaInicial: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val x = ExpeditaTema.colores
    if (esCompacto()) {
        var enSeccion by remember { mutableStateOf(abiertaInicial) }
        if (!enSeccion) {
            Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = margenLateral(), vertical = 16.dp)) {
                Text(titulo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 12.dp))
                Lista {
                    for (s in secciones) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).anilloFoco(MaterialTheme.shapes.small).clickable(role = Role.Button) { alElegir(s); enSeccion = true }.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Icon(Iconos.Derecha, contentDescription = null, tint = x.grafito)
                        }
                        Separador()
                    }
                }
            }
        } else {
            Column(modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ enSeccion = false }, Modifier.size(48.dp)) { Icon(Iconos.Izquierda, contentDescription = "Volver a ") }
                    Text(titulo, style = MaterialTheme.typography.labelLarge, color = x.grafito)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = margenLateral()).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(actual, style = MaterialTheme.typography.headlineSmall)
                    contenido()
                }
            }
        }
        return
    }
    Row(modifier.fillMaxSize().padding(horizontal = margenLateral()), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(Modifier.width(220.dp).padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 12.dp))
            for (s in secciones) {
                val activa = s == actual
                Text(
                    s,
                    Modifier.fillMaxWidth().heightIn(min = 40.dp).clip(MaterialTheme.shapes.small)
                        .background(if (activa) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .anilloFoco(MaterialTheme.shapes.small).clickable(role = Role.Tab) { alElegir(s) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (activa) x.tinta else x.grafito,
                )
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 32.dp).widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(actual, style = MaterialTheme.typography.headlineSmall)
            contenido()
        }
    }
}

/** Fila de ajuste: [nombre] con su [explicacion] en Grafito a la izquierda y el [control] a la derecha (debajo en compacto). */
@Composable
fun FilaAjuste(nombre: String, explicacion: String? = null, modifier: Modifier = Modifier, control: @Composable () -> Unit) {
    val textos: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(nombre, style = MaterialTheme.typography.labelLarge)
            if (explicacion != null) Text(explicacion, style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
        }
    }
    Column(modifier.fillMaxWidth()) {
        if (esCompacto()) {
            Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                textos(Modifier)
                control()
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                textos(Modifier.weight(1f))
                control()
            }
        }
        Separador()
    }
}

/** Zona delicada al final de una sección: borde y título en Lacre para acciones destructivas o irreversibles. */
@Composable
fun ZonaDelicada(modifier: Modifier = Modifier, titulo: String = "Zona delicada", contenido: @Composable ColumnScope.() -> Unit) {
    val x = ExpeditaTema.colores
    Column(
        modifier.fillMaxWidth().padding(top = 16.dp).clip(MaterialTheme.shapes.large).border(1.dp, x.lacre.copy(alpha = 0.45f), MaterialTheme.shapes.large).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = x.lacre)
        contenido()
    }
}

/**
 * Control segmentado: una fila de opciones excluyentes con borde de control; la elegida va en Tinta con texto Papel.
 * Cada opción es un radio para los lectores de pantalla y se alcanza con Tab.
 */
@Composable
fun <T> ControlSegmentado(
    opciones: List<T>,
    elegida: T,
    texto: (T) -> String,
    alElegir: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val x = ExpeditaTema.colores
    val forma = MaterialTheme.shapes.small
    Row(
        modifier.clip(forma).border(x.anchoBordeControl, x.bordeControl, forma).background(x.hoja),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        for (o in opciones) {
            val activa = o == elegida
            Box(
                Modifier.heightIn(min = altoControl()).widthIn(min = 56.dp)
                    .background(if (activa) x.tinta else Color.Transparent)
                    .anilloFoco(forma)
                    .selectable(activa, role = Role.RadioButton, onClick = { alElegir(o) })
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(texto(o), style = MaterialTheme.typography.labelLarge, color = if (activa) x.papel else x.tinta, maxLines = 1)
            }
        }
    }
}
