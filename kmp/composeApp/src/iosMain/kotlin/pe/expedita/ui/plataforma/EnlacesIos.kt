@file:OptIn(ExperimentalForeignApi::class)

package pe.expedita.ui.plataforma

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL

internal object RegistroEnlacesIos {
    var ruta: String = ""
}

/**
 * Enlaces entrantes para Swift (universal links `https://<dominio>/avance/<token>` y esquema `expedita://`).
 *
 * Desde `ContentView.swift`:
 * ```swift
 * .onOpenURL { url in
 *     if EnlacesIos.shared.abrir(url: url.absoluteString) { /* recrear la vista para releer la ruta */ }
 * }
 * ```
 * `rutaInicial()` solo se lee al arrancar la UI, por eso Swift recrea el controlador cuando esto devuelve true.
 */
object EnlacesIos {
    /** Último enlace `expedita://...` (retorno de Supabase Auth), o null. */
    var enlaceAuth: String? = null
        private set

    /** @return true si el enlace es una ruta pública de la app (`/avance/<token>`, `/privacidad`) y cambió la ruta inicial. */
    fun abrir(url: String): Boolean {
        val nsUrl = NSURL.URLWithString(url) ?: return false
        return when (nsUrl.scheme) {
            "https", "http" -> {
                val path = nsUrl.path.orEmpty()
                if (path.startsWith("/avance/") || path == "/privacidad") {
                    val cambio = RegistroEnlacesIos.ruta != path
                    RegistroEnlacesIos.ruta = path
                    cambio
                } else false
            }
            "expedita" -> {
                enlaceAuth = url
                false
            }
            else -> false
        }
    }
}
