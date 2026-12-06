package pe.expedita.ui.ajustes

import pe.expedita.ui.componentes.BotonContorno
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.expedita.domain.Rol
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.ayuda.BotonAyuda
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextOverflow
import pe.expedita.ui.componentes.PlantillaAjustes
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.fase2b.Pestanas

/** Dos paneles lado a lado en pantallas anchas; apilados en las angostas. */
@Composable
internal fun PanelesAjustes(izquierda: @Composable () -> Unit, derecha: @Composable () -> Unit) {
    if (LocalAnchoAmplio.current) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) { izquierda() }
            Column(Modifier.weight(1f)) { derecha() }
        }
    } else {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            izquierda()
            derecha()
        }
    }
}

/** Secciones de Ajustes, en orden. El id es el valor de `?pestana=`. */
val PESTANAS_AJUSTES = listOf(
    "equipo" to "Equipo",
    "plazos" to "Plazos",
    "importar" to "Importar",
    "exportar" to "Exportar",
    "sinoe" to "SINOE",
    "drive" to "Drive",
    "recordatorio" to "Recordatorio",
    "actividad" to "Actividad",
    "accesibilidad" to "Accesibilidad",
)

/** Secciones que ve cualquier persona (no solo administradores). */
private val SECCIONES_LIBRES = setOf("accesibilidad")

/** Tema de ayuda de cada pestaña */
private val AYUDA_PESTANA = mapOf(
    "equipo" to "equipo",
    "plazos" to "plazos",
    "importar" to "importar",
    "sinoe" to "sinoe",
    "drive" to "drive",
    "recordatorio" to "recordatorio",
)

/**
 * Ajustes (anatomía «Ajustes»: índice de secciones a la izquierda y la sección elegida al lado): equipo, plazos, importar,
 * exportar, SINOE, Drive, recordatorio y actividad (solo administradores) y accesibilidad (todos).
 *
 * @param pestanaInicial valor de `?pestana=` (equipo, plazos, importar, exportar, sinoe, drive, recordatorio, actividad, accesibilidad)
 * @param alNavegar recibe rutas de la web («/primeros-pasos», «/ayuda», …)
 * @param alAbrirExpediente abre la ficha de un expediente
 */
@Composable
fun PantallaAjustes(
    alNavegar: (String) -> Unit,
    alAbrirExpediente: (String) -> Unit,
    pestanaInicial: String? = null,
) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val admin = d.sesion.miembro.rol == Rol.ADMIN
    val visibles = PESTANAS_AJUSTES.filter { admin || it.first in SECCIONES_LIBRES }
    val porDefecto = if (admin) "plazos" else "accesibilidad"
    var pestana by remember(pestanaInicial, admin) { mutableStateOf(visibles.map { it.first }.firstOrNull { it == pestanaInicial } ?: porDefecto) }
    val nombre = visibles.firstOrNull { it.first == pestana }?.second ?: visibles.first().second

    PlantillaAjustes(
        secciones = visibles.map { it.second },
        actual = nombre,
        alElegir = { s -> visibles.firstOrNull { it.second == s }?.let { pestana = it.first } },
        abiertaInicial = pestanaInicial != null,
    ) {
        // Dentro de una sección ya no hay sitio para dos paneles lado a lado.
        CompositionLocalProvider(LocalAnchoAmplio provides false) {
            if (admin) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(d.sesion.orgNombre, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = ExpeditaTema.colores.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BotonContorno("Primeros pasos", { alNavegar("/primeros-pasos") })
                    AYUDA_PESTANA[pestana]?.let { BotonAyuda(it, alNavegar) }
                }
            }
            when (pestana) {
                "equipo" -> PestanaEquipo()
                "plazos" -> PestanaPlazos()
                "importar" -> PestanaImportar()
                "exportar" -> PestanaExportar()
                "sinoe" -> PestanaSinoe()
                "drive" -> PestanaDrive(alAbrirExpediente)
                "recordatorio" -> PestanaRecordatorio()
                "actividad" -> PestanaActividad()
                "accesibilidad" -> SeccionAccesibilidad()
            }
        }
    }
}
