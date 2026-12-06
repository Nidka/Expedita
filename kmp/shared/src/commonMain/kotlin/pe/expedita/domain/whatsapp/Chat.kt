package pe.expedita.domain.whatsapp

import kotlinx.datetime.LocalDate
import pe.expedita.domain.shared.ESPACIO
import pe.expedita.domain.shared.parsearFechaISO

/** Mensaje de un chat exportado de WhatsApp («Exportar chat» → «Sin archivos»). */
data class MensajeChat(
    val id: String,
    val autor: String,
    val fecha: LocalDate,
    val hora: String,
    val texto: String,
)

// Android: «05/11/2026, 14:33 - Nombre: texto»   iPhone: «[5/11/26, 14:33:05] Nombre: texto»
// Marca de izquierda a derecha U+200E opcional al inicio. \d → [0-9]; \s → clase equivalente a la de JS.
private val LINEA = Regex(
    "^‎?\\[?([0-9]{1,2})/([0-9]{1,2})/([0-9]{2,4}),?[$ESPACIO]+([0-9]{1,2}:[0-9]{2})(?::[0-9]{2})?[$ESPACIO]*" +
        "(?:[ap]\\.?[$ESPACIO]?m\\.?)?\\]?[$ESPACIO]*(?:-[$ESPACIO]*)?([^:]{1,60}?):[$ESPACIO](.*)$",
    RegexOption.IGNORE_CASE,
)

/** Mensajes del sistema o adjuntos omitidos que no son acciones. */
private val RUIDO = Regex(
    "^(<?(multimedia|archivo|imagen|video|audio|sticker|documento)[$ESPACIO]+omitid[oa]>?|<media omitted>|este mensaje fue eliminado|se eliminó este mensaje|los mensajes y las llamadas están cifrados)",
    RegexOption.IGNORE_CASE,
)

/** U+200E, U+200F y U+202A–U+202E: marcas de dirección que WhatsApp mete en el texto. */
private val RE_MARCAS = Regex("[‎‏‪-‮]")
private val RE_CRLF = Regex("\r\n?")

private fun fechaISO(d: String, m: String, a: String): LocalDate? {
    val anio = if (a.length == 2) "20$a" else a
    return parsearFechaISO("$anio-${m.padStart(2, '0')}-${d.padStart(2, '0')}")
}

private class Borrador(val autor: String, val fecha: LocalDate, val hora: String, var texto: String)

/** Convierte el texto exportado en mensajes. Las líneas sin encabezado continúan el mensaje anterior. */
fun leerChat(texto: String): List<MensajeChat> {
    val mensajes = ArrayList<Borrador>()
    for (cruda in texto.replace(RE_CRLF, "\n").split("\n")) {
        val linea = cruda.replace(RE_MARCAS, "")
        val m = LINEA.find(linea)
        val fecha = m?.let { fechaISO(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
        if (m != null && fecha != null) {
            val g = m.groupValues
            mensajes.add(Borrador(g[5].trim(), fecha, g[4].padStart(5, '0'), g[6].trim()))
        } else if (mensajes.isNotEmpty() && linea.isNotBlank()) {
            mensajes.last().texto += "\n" + linea.trim()
        }
    }
    return mensajes
        .filter { it.texto.isNotEmpty() && !RUIDO.containsMatchIn(it.texto) }
        .mapIndexed { i, x -> MensajeChat("${x.fecha}T${x.hora}-$i", x.autor, x.fecha, x.hora, x.texto) }
}

/** Solo los mensajes desde una fecha (inclusive) y, si se indica, de ciertos autores. */
fun filtrarMensajes(mensajes: List<MensajeChat>, desde: LocalDate? = null, autores: List<String>? = null): List<MensajeChat> {
    val permitidos = if (!autores.isNullOrEmpty()) autores.map { it.lowercase() }.toSet() else null
    return mensajes.filter { m ->
        (desde == null || m.fecha >= desde) && (permitidos == null || m.autor.lowercase() in permitidos)
    }
}
