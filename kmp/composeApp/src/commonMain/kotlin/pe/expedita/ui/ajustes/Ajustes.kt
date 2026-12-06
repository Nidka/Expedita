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
import pe.expedita.ui.componentes.EncabezadoPagina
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

/** Pestañas de Ajustes, en el orden de la web. El id es el valor de `?pestana=`. */
val PESTANAS_AJUSTES = listOf(
    "equipo" to "Equipo",
    "plazos" to "Plazos",
    "importar" to "Importar",
    "exportar" to "Exportar",
    "sinoe" to "SINOE",
    "drive" to "Drive",
    "recordatorio" to "Recordatorio",
    "actividad" to "Actividad",
)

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
 * Ajustes del estudio (Ajustes.tsx): equipo, plazos, importar, exportar, SINOE, Drive, recordatorio y actividad.
 * Solo administradores.
 *
 * @param pestanaInicial valor de `?pestana=` (equipo, plazos, importar, exportar, sinoe, drive, recordatorio, actividad)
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
    var pestana by remember(pestanaInicial) { mutableStateOf(PESTANAS_AJUSTES.map { it.first }.firstOrNull { it == pestanaInicial } ?: "equipo") }

    if (d.sesion.miembro.rol != Rol.ADMIN) {
        EstadoVacio("Solo los administradores pueden cambiar los ajustes")
        return
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                EncabezadoPagina(
                    "Ajustes",
                    d.sesion.orgNombre,
                    acciones = { BotonContorno("Primeros pasos", { alNavegar("/primeros-pasos") }) },
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Pestanas(PESTANAS_AJUSTES.map { it.first }, pestana, { id -> PESTANAS_AJUSTES.first { it.first == id }.second }, { pestana = it })
                    }
                    AYUDA_PESTANA[pestana]?.let { BotonAyuda(it, alNavegar) }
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
                }
            }
        }
    }
}

