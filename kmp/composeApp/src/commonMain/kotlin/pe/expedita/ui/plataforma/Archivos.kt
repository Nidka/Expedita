package pe.expedita.ui.plataforma

/**
 * Entrega un archivo generado por la app (Word, CSV, ICS…) a la persona.
 * Web: descarga del navegador. Android/iOS: pendiente (TODO: hoja de compartir del sistema).
 *
 * @return false si la plataforma todavía no lo soporta: quien llama debe avisarlo a la persona.
 */
expect fun guardarArchivo(nombre: String, mime: String, bytes: ByteArray): Boolean
