package pe.expedita.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import pe.expedita.ui.tema.entradaAviso
import pe.expedita.ui.tema.reducirMovimiento
import pe.expedita.ui.tema.salidaAviso

/**
 * Anfitrión de avisos (reemplaza a `SnackbarHost`): el aviso entra subiendo 16 dp con fundido y sale con
 * [salidaAviso]. Se anuncia a los lectores de pantalla (liveRegion).
 */
@Composable
fun AnfitrionAvisos(estado: SnackbarHostState, modifier: Modifier = Modifier) {
    val actual = estado.currentSnackbarData
    var ultimo by remember { mutableStateOf<SnackbarData?>(null) }
    LaunchedEffect(actual) { if (actual != null) ultimo = actual }
    val reducido = reducirMovimiento()
    val px = with(LocalDensity.current) { (16 * density).toInt() }
    AnimatedVisibility(
        visible = actual != null,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        enter = entradaAviso(reducido, px),
        exit = salidaAviso(reducido, px),
    ) {
        (actual ?: ultimo)?.let { Snackbar(it) }
    }
}
