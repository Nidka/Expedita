package pe.expedita.ui.plataforma

import android.provider.OpenableColumns
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import pe.expedita.BuildConfig

actual fun origenApp(): String = BuildConfig.EXPEDITA_URL_PUBLICA.trimEnd('/')

actual val seleccionarArchivoDisponible: Boolean = true

private fun mimesDe(extensiones: String): Array<String> {
    val mimes = extensiones.split(',', ' ', ';')
        .map { it.trim().lowercase().removePrefix(".") }
        .filter { it.isNotEmpty() }
        .mapNotNull {
            when (it) {
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "xls" -> "application/vnd.ms-excel"
                "csv" -> "text/csv"
                "pdf" -> "application/pdf"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                else -> null
            }
        }
    // Algunos proveedores devuelven application/octet-stream: se incluye para no ocultar archivos válidos.
    return if (mimes.isEmpty()) arrayOf("*/*") else (mimes + "application/octet-stream").toTypedArray()
}

/** Selector de documentos del sistema (OpenDocument), registrado directamente en el `activityResultRegistry`. */
actual fun seleccionarArchivo(extensiones: String, alElegir: (nombre: String, bytes: ByteArray) -> Unit) {
    val activity = activityActual() ?: return
    var lanzador: ActivityResultLauncher<Array<String>>? = null
    lanzador = activity.activityResultRegistry.register(
        siguienteClaveResultado(),
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        lanzador?.unregister()
        if (uri != null) {
            try {
                val resolver = activity.contentResolver
                val nombre = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: uri.lastPathSegment ?: "archivo"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) alElegir(nombre, bytes)
            } catch (e: Exception) {
                println("seleccionarArchivo: no se pudo leer el archivo: ${e.message}")
            }
        }
    }
    lanzador?.launch(mimesDe(extensiones))
}

actual fun rutaInicial(): String = rutaDeEnlaceAndroid()

actual fun prefiereReducirMovimiento(): Boolean = false
