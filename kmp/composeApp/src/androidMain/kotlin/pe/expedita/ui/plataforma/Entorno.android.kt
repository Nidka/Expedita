package pe.expedita.ui.plataforma

// TODO: configurar el dominio público de la app.
actual fun origenApp(): String = ""

actual val seleccionarArchivoDisponible: Boolean = false

// TODO: ActivityResultContracts.OpenDocument.
actual fun seleccionarArchivo(extensiones: String, alElegir: (nombre: String, bytes: ByteArray) -> Unit) {
    println("seleccionarArchivo($extensiones): pendiente en Android")
}

actual fun rutaInicial(): String = ""
