package pe.expedita.ui

import androidx.compose.runtime.staticCompositionLocalOf
import pe.expedita.domain.Id

/** Abre el buscador global (Ctrl/⌘ + K en la web). */
val LocalBuscar = staticCompositionLocalOf<() -> Unit> { {} }

/** Abre el formulario «Programar audiencia», con el expediente ya elegido si se conoce. */
val LocalProgramarAudiencia = staticCompositionLocalOf<(Id?) -> Unit> { {} }

/** Navega a una ruta con forma de dirección web («/ajustes?pestana=sinoe», «/ayuda#plazos»…). Ver [navegarARuta] en el Shell. */
val LocalNavegar = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Alterna entre tema claro y oscuro (atajo «T»). */
val LocalAlternarTema = staticCompositionLocalOf<() -> Unit> { {} }

/** Abre el diálogo de atajos de teclado (atajo «?»). */
val LocalVerAtajos = staticCompositionLocalOf<() -> Unit> { {} }
