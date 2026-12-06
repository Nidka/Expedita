package pe.expedita.ui.expedientes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.tema.Iconos
import pe.expedita.ui.tema.tweenCorto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.expedita.ui.componentes.CampoTexto
import pe.expedita.ui.esCompacto
import pe.expedita.ui.tema.ExpeditaTema

/**
 * Barra de herramientas de una lista (plantilla «Lista con detalle»): buscar en la lista, chips de filtro, orden y contador.
 * En compacto todo va apilado a lo ancho; en el resto, buscar y orden comparten línea.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HerramientasLista(
    busqueda: String,
    alBuscar: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    contador: String? = null,
    orden: (@Composable (Modifier) -> Unit)? = null,
    conBusqueda: Boolean = true,
    filtros: (@Composable () -> Unit)? = null,
) {
    val compacto = esCompacto()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (conBusqueda) FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            CampoTexto(busqueda, alBuscar, "Buscar en la lista", Modifier.then(if (compacto) Modifier.fillMaxWidth() else Modifier.width(360.dp)), placeholder = placeholder)
            if (orden != null) orden(if (compacto) Modifier.fillMaxWidth() else Modifier.width(220.dp))
        }
        if (filtros != null) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) { filtros() }
        }
        if (contador != null) {
            Text(contador, style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
        }
    }
}

/**
 * «Más opciones»: lo avanzado queda plegado por defecto («Entrada tranquila») y se despliega con animación corta.
 * [inicialAbierto] sirve para abrirlo cuando ya hay datos en esos campos.
 */
@Composable
fun MasOpciones(modifier: Modifier = Modifier, texto: String = "Más opciones", inicialAbierto: Boolean = false, contenido: @Composable () -> Unit) {
    var abierto by remember { mutableStateOf(inicialAbierto) }
    Column(modifier.fillMaxWidth().animateContentSize(tweenCorto()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BotonTexto(if (abierto) "Menos opciones" else texto, { abierto = !abierto }, icono = Iconos.Abajo)
        AnimatedVisibility(
            abierto,
            enter = fadeIn(tweenCorto()) + expandVertically(tweenCorto()),
            exit = fadeOut(tweenCorto()) + shrinkVertically(tweenCorto()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { contenido() }
        }
    }
}
