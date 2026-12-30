package pe.expedita.application.casosuso

import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import pe.expedita.application.Contenedor
import pe.expedita.application.MensajeCorreo
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.notificaciones.extraerDeCorreo
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.shared.hoyEnLima
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

data class ResultadoSinoe(
    val nuevas: List<Notificacion>,
    /** Correos que no traen un número de expediente reconocible (se informan, no se registran) */
    val sinNumero: List<MensajeCorreo>,
    val yaRegistrados: Int,
)

internal val RE_DUPLICADO = Regex("duplicate key|ya existe|unique", RegexOption.IGNORE_CASE)

/**
 * Equivale a `new Date(texto)` para las fechas que entrega el script de Gmail (ISO 8601).
 * Un texto sin huso horario (`2026-11-04T20:30:00`) o solo con fecha se toma como UTC.
 */
internal fun instanteDeTexto(texto: String): Instant {
    try {
        return Instant.parse(texto)
    } catch (_: IllegalArgumentException) {
    }
    try {
        return LocalDateTime.parse(texto).toInstant(TimeZone.UTC)
    } catch (_: IllegalArgumentException) {
    }
    return LocalDate.parse(texto).let { LocalDateTime(it.year, it.month.ordinal + 1, it.day, 0, 0).toInstant(TimeZone.UTC) }
}

/**
 * RF-11: registra en la bandeja los avisos del SINOE llegados a Gmail.
 * Cada correo se registra una sola vez (por su id); el plazo se completa al revisar el aviso.
 */
suspend fun importarAvisosSinoe(c: Contenedor, mensajes: List<MensajeCorreo>): ResultadoSinoe {
    val existentes = c.notificaciones.listar().mapNotNull { it.origenRef }.filter { it.isNotEmpty() }.toMutableSet()
    val nuevas = ArrayList<Notificacion>()
    val sinNumero = ArrayList<MensajeCorreo>()
    var yaRegistrados = 0
    var calendario: CalendarioHabil? = null

    // Del más antiguo al más nuevo, para que la bandeja quede en orden
    for (m in mensajes.sortedBy { it.fecha }) {
        if (m.id in existentes) {
            yaRegistrados++
            continue
        }
        val datos = extraerDeCorreo("${m.asunto}\n${m.texto}")
        val numero = datos.numero
        if (numero.isNullOrEmpty()) {
            sinNumero.add(m)
            continue
        }
        val cal = calendario ?: calendarioDeOrg(c).also { calendario = it }
        try {
            val r = registrarNotificacion(
                c,
                RegistrarNotificacionCmd(
                    numero = numero,
                    asunto = m.asunto.trim().ifEmpty { "Aviso del SINOE" },
                    recibido = hoyEnLima(instanteDeTexto(m.fecha)),
                    casilla = true,
                    texto = m.texto,
                    origen = OrigenNotificacion.GMAIL,
                    origenRef = m.id,
                ),
                cal,
            )
            nuevas.add(r.notificacion)
            existentes.add(m.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Otro miembro lo registró en paralelo (restricción única por correo): no es un error
            if (RE_DUPLICADO.containsMatchIn(e.message ?: "")) yaRegistrados++ else throw e
        }
    }
    return ResultadoSinoe(nuevas, sinNumero, yaRegistrados)
}
