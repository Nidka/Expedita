@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package pe.expedita.ui.plataforma

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController

/**
 * Escribe el archivo en el directorio temporal y presenta la hoja de compartir (UIActivityViewController)
 * desde el controlador visible. Debe llamarse en el hilo principal (los eventos de Compose ya lo están).
 */
actual fun guardarArchivo(nombre: String, mime: String, bytes: ByteArray): Boolean {
    val superior = controladorSuperior() ?: return false
    val limpio = nombre.replace(Regex("[\\/:*?\"<>|]"), "_").ifBlank { "archivo" }
    val ruta = NSTemporaryDirectory().trimEnd('/') + "/" + limpio
    if (!NSFileManager.defaultManager.createFileAtPath(ruta, contents = bytes.aNSData(), attributes = null)) return false
    val hoja = UIActivityViewController(activityItems = listOf(NSURL.fileURLWithPath(ruta)), applicationActivities = null)
    // En iPad la hoja es un popover y necesita un ancla.
    hoja.popoverPresentationController?.apply {
        sourceView = superior.view
        sourceRect = superior.view.bounds
    }
    superior.presentViewController(hoja, animated = true, completion = null)
    return true
}
