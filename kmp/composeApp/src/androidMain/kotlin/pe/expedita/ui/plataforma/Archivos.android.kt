package pe.expedita.ui.plataforma

import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Escribe el archivo en `cacheDir/compartir/` y abre la hoja de compartir del sistema (ACTION_SEND con FileProvider).
 * Requiere el provider `${applicationId}.fileprovider` declarado en el manifiesto de androidApp.
 */
actual fun guardarArchivo(nombre: String, mime: String, bytes: ByteArray): Boolean {
    val activity = activityActual() ?: return false
    return try {
        val carpeta = File(activity.cacheDir, "compartir").also { it.mkdirs() }
        val limpio = nombre.replace(Regex("[\\/:*?\"<>|]"), "_").ifBlank { "archivo" }
        val archivo = File(carpeta, limpio)
        archivo.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(activity, activity.packageName + ".fileprovider", archivo)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = mime.ifBlank { "application/octet-stream" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, limpio)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(Intent.createChooser(envio, limpio))
        true
    } catch (e: Exception) {
        false
    }
}
