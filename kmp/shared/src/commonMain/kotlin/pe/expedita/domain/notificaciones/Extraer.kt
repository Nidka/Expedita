package pe.expedita.domain.notificaciones

import kotlinx.datetime.LocalDate
import pe.expedita.domain.expediente.extraerNumeroExpediente
import pe.expedita.domain.shared.ESPACIO
import pe.expedita.domain.shared.parsearFechaISO

data class DatosExtraidos(
    val numero: String? = null,
    val asunto: String? = null,
    val recibido: LocalDate? = null,
    val casilla: Boolean,
)

private val RE_ASUNTO_LINEA = Regex("^[$ESPACIO]*asunto[$ESPACIO]*:[$ESPACIO]*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
private val RE_ASUNTO_RESOLUCION =
    Regex("(RESOLUCI[OÓ]N[$ESPACIO]*(?:N[°º.o]*[$ESPACIO]*)?[0-9]+[^\\n]{0,80})", RegexOption.IGNORE_CASE)
private val RE_FECHA = Regex("([0-9]{1,2})[/-]([0-9]{1,2})[/-]([0-9]{4})")
private val RE_CASILLA = Regex("casilla|SINOE|notificaci[oó]n electr[oó]nica", RegexOption.IGNORE_CASE)

/** Extracción sin IA (RF-07): número, asunto y fecha a partir del texto pegado del correo. */
fun extraerDeCorreo(texto: String): DatosExtraidos {
    val numero = extraerNumeroExpediente(texto)?.numero?.valor
    val asunto = RE_ASUNTO_LINEA.find(texto)?.groupValues?.get(1)?.trim()
        ?: RE_ASUNTO_RESOLUCION.find(texto)?.groupValues?.get(1)?.trim()

    var recibido: LocalDate? = null
    val m = RE_FECHA.find(texto)
    if (m != null) {
        val g = m.groupValues
        recibido = parsearFechaISO("${g[3]}-${g[2].padStart(2, '0')}-${g[1].padStart(2, '0')}")
    }
    val casilla = RE_CASILLA.containsMatchIn(texto)
    return DatosExtraidos(numero, asunto, recibido, casilla)
}
