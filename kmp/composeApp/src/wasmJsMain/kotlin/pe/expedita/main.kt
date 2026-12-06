package pe.expedita

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // Los enlaces de correo (magic link, recuperar contraseña) vuelven a este mismo origen.
    // Se monta en #app (fijo al tamaño de la ventana) para que la app siga el tamaño del navegador al redimensionar.
    ComposeViewport(document.getElementById("app")!!) { App(urlRedireccion = window.location.origin) }
}
