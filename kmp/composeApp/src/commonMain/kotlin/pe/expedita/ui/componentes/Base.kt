package pe.expedita.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.recursos.Res
import pe.expedita.recursos.michi_alerta
import pe.expedita.recursos.michi_balanza
import pe.expedita.recursos.michi_corriendo
import pe.expedita.recursos.michi_durmiendo
import pe.expedita.recursos.michi_enojado
import pe.expedita.recursos.michi_espaldas
import pe.expedita.recursos.michi_feliz
import pe.expedita.recursos.michi_libros
import pe.expedita.recursos.michi_martillo
import pe.expedita.recursos.michi_pensando
import pe.expedita.recursos.michi_saludando
import pe.expedita.recursos.michi_sentado
import pe.expedita.ui.fechaMuyCorta
import pe.expedita.ui.tema.ExpeditaTema
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

/** Poses de Michi, la mascota (src/assets/michi). */
enum class Pose { SENTADO, CORRIENDO, ENOJADO, ALERTA, SALUDANDO, DURMIENDO, FELIZ, PENSANDO, LIBROS, ESPALDAS, MARTILLO, BALANZA }

@Composable
fun Michi(pose: Pose, modifier: Modifier = Modifier, descripcion: String? = null) {
    val recurso = when (pose) {
        Pose.SENTADO -> Res.drawable.michi_sentado
        Pose.CORRIENDO -> Res.drawable.michi_corriendo
        Pose.ENOJADO -> Res.drawable.michi_enojado
        Pose.ALERTA -> Res.drawable.michi_alerta
        Pose.SALUDANDO -> Res.drawable.michi_saludando
        Pose.DURMIENDO -> Res.drawable.michi_durmiendo
        Pose.FELIZ -> Res.drawable.michi_feliz
        Pose.PENSANDO -> Res.drawable.michi_pensando
        Pose.LIBROS -> Res.drawable.michi_libros
        Pose.ESPALDAS -> Res.drawable.michi_espaldas
        Pose.MARTILLO -> Res.drawable.michi_martillo
        Pose.BALANZA -> Res.drawable.michi_balanza
    }
    Image(painterResource(recurso), contentDescription = descripcion, modifier = modifier)
}

/** Contenedor de página: ancho máximo centrado y márgenes. */
@Composable
fun Pagina(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 1100.dp).fillMaxWidth().padding(horizontal = 16.dp)) { contenido() }
    }
}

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
) {
    FlowRow(
        modifier.fillMaxWidth().padding(top = 20.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.widthIn(min = 240.dp, max = 640.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
            if (descripcion != null) {
                Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (acciones != null || ayuda != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                acciones?.invoke()
                if (ayuda != null) pe.expedita.ui.ayuda.BotonAyuda(ayuda, pe.expedita.ui.LocalNavegar.current)
            }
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
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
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
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { Column { contenido() } }
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
            .height(IntrinsicSize.Min)
            .then(if (alPulsar != null) Modifier.clickable(onClick = alPulsar) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (estado != null) Box(Modifier.width(4.dp).fillMaxHeight().background(colorFranja(estado)))
        Row(
            Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitulo != null) {
                    Text(
                        subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

/** Insignia de estado: siempre con texto, nunca solo color. */
@Composable
fun Insignia(severidad: Severidad, texto: String? = null, modifier: Modifier = Modifier) {
    val x = ExpeditaTema.colores
    val (fondo, tinta, predeterminado) = when (severidad) {
        Severidad.VENCIDO -> Triple(x.destructivoSuave, MaterialTheme.colorScheme.error, "Vencido")
        Severidad.URGENTE -> Triple(x.advertenciaSuave, x.advertenciaTexto, "Urgente")
        Severidad.PROXIMO -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, "Próximo")
        Severidad.INFO -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "Info")
    }
    Text(
        texto ?: predeterminado,
        modifier.clip(CircleShape).background(fondo).padding(horizontal = 10.dp, vertical = 2.dp),
        color = tinta,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
    )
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

/** Estado vacío con Michi, un título y un texto breve. */
@Composable
fun EstadoVacio(
    titulo: String,
    pose: Pose = Pose.PENSANDO,
    modifier: Modifier = Modifier,
    texto: String? = null,
    accion: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Michi(pose, Modifier.size(96.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
        if (texto != null) {
            Text(
                texto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
        }
        accion?.invoke()
    }
}

/** Texto en monoespaciada (números de expediente). */
@Composable
fun Mono(texto: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, maxLines: Int = 1) {
    Text(texto, modifier, color = color, fontFamily = FontFamily.Monospace, fontSize = 13.sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** Código corto del expediente en una pastilla. */
@Composable
fun Codigo(texto: String) {
    Text(
        texto,
        Modifier.clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 6.dp, vertical = 1.dp),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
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
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
    IconButton(alPulsar, modifier) { Icon(icono, contentDescription = descripcion) }
}

@Composable
fun Cargando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Michi(Pose.CORRIENDO, Modifier.size(96.dp))
            Text("Abriendo tu estudio…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
