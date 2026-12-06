package pe.expedita

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // Los enlaces de correo (magic link, recuperar contraseña) vuelven a este mismo origen.
    ComposeViewport { App(urlRedireccion = window.location.origin) }
}
