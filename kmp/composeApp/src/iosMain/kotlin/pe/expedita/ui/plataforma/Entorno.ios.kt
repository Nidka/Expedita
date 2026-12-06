@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package pe.expedita.ui.plataforma

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import pe.expedita.BuildConfig
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject

actual fun origenApp(): String = BuildConfig.EXPEDITA_URL_PUBLICA.trimEnd('/')

actual val seleccionarArchivoDisponible: Boolean = true

/** El selector solo guarda una referencia débil a su delegado: se retiene aquí mientras está abierto. */
private var delegadoActivo: DelegadoSelector? = null

private class DelegadoSelector(
    private val alElegir: (nombre: String, bytes: ByteArray) -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        delegadoActivo = null
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return
        val datos = NSData.dataWithContentsOfURL(url) ?: return
        alElegir(url.lastPathComponent ?: "archivo", datos.aByteArray())
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        delegadoActivo = null
    }
}

/** Selector de documentos del sistema (UIDocumentPickerViewController, iOS 14+), con copia local del archivo. */
actual fun seleccionarArchivo(extensiones: String, alElegir: (nombre: String, bytes: ByteArray) -> Unit) {
    val superior = controladorSuperior() ?: return
    val tipos = extensiones.split(',', ' ', ';')
        .map { it.trim().removePrefix(".") }
        .filter { it.isNotEmpty() }
        .mapNotNull { UTType.typeWithFilenameExtension(it) }
        .ifEmpty { listOfNotNull(UTTypeItem) }
    val delegado = DelegadoSelector(alElegir)
    delegadoActivo = delegado
    val selector = UIDocumentPickerViewController(forOpeningContentTypes = tipos, asCopy = true)
    selector.delegate = delegado
    superior.presentViewController(selector, animated = true, completion = null)
}

actual fun rutaInicial(): String = RegistroEnlacesIos.ruta

actual fun prefiereReducirMovimiento(): Boolean = false
