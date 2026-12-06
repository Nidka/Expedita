package pe.expedita.application

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import pe.expedita.domain.shared.sumarDias
import pe.expedita.domain.shared.textoJs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Parte pura de `exportar.ts`: iCalendar, enlace de Google Calendar y CSV.
 * No se porta `descargar` (crea un Blob y un enlace en el DOM: es propio del navegador).
 */
data class EventoAgenda(
    val uid: String,
    val titulo: String,
    val descripcion: String? = null,
    val fecha: LocalDate,
    /** HH:MM en hora de Lima; sin hora = evento de día completo */
    val hora: String? = null,
    val lugar: String? = null,
)

private val RE_SALTO = Regex("\r?\n")

private fun escICS(s: String): String =
    s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(RE_SALTO, "\\n")

/** Pliega líneas a 75 octetos aprox. (RFC 5545). */
private fun plegar(l: String): String = if (l.isEmpty()) l else l.chunked(73).joinToString("\r\n ")

private fun dos(n: Int) = n.toString().padStart(2, '0')

/** `AAAAMMDDTHHMMSSZ` de un instante en UTC. */
private fun formatoUtc(i: Instant): String {
    val d = i.toLocalDateTime(TimeZone.UTC)
    return "${d.year.toString().padStart(4, '0')}${dos(d.month.ordinal + 1)}${dos(d.day)}T${dos(d.hour)}${dos(d.minute)}${dos(d.second)}Z"
}

private fun sinGuiones(f: LocalDate) = f.toString().replace("-", "")

private fun partesHora(hora: String): Pair<Int, Int> {
    val p = hora.split(":")
    return p[0].trim().toInt() to p[1].trim().toInt()
}

/** Lima es UTC−5 todo el año: se convierte a UTC para no depender de VTIMEZONE. */
private fun aUtc(fecha: LocalDate, hora: String): String {
    val (h, m) = partesHora(hora)
    val base = LocalDateTime(fecha.year, fecha.month.ordinal + 1, fecha.day, 0, 0).toInstant(TimeZone.UTC)
    return formatoUtc(base + (h + 5).hours + m.minutes)
}

fun generarICS(eventos: List<EventoAgenda>, nombre: String = "Expedita", ahora: Instant = Clock.System.now()): String {
    val sello = formatoUtc(ahora)
    val lineas = arrayListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Expedita//Plazos//ES", "CALSCALE:GREGORIAN", "X-WR-CALNAME:${escICS(nombre)}")
    for (e in eventos) {
        lineas.add("BEGIN:VEVENT")
        lineas.add("UID:${e.uid}@expedita")
        lineas.add("DTSTAMP:$sello")
        if (!e.hora.isNullOrEmpty()) {
            val (h, m) = partesHora(e.hora)
            val fin = "${dos(minOf(h + 1, 23))}:${dos(m)}"
            lineas.add("DTSTART:${aUtc(e.fecha, e.hora)}")
            lineas.add("DTEND:${aUtc(e.fecha, fin)}")
        } else {
            lineas.add("DTSTART;VALUE=DATE:${sinGuiones(e.fecha)}")
            lineas.add("DTEND;VALUE=DATE:${sinGuiones(sumarDias(e.fecha, 1))}")
        }
        lineas.add("SUMMARY:${escICS(e.titulo)}")
        if (!e.descripcion.isNullOrEmpty()) lineas.add("DESCRIPTION:${escICS(e.descripcion)}")
        if (!e.lugar.isNullOrEmpty()) lineas.add("LOCATION:${escICS(e.lugar)}")
        for ((disparo, texto) in listOf("-P1D" to "Mañana", "-PT1H" to "En una hora")) {
            lineas.add("BEGIN:VALARM")
            lineas.add("ACTION:DISPLAY")
            lineas.add("DESCRIPTION:${escICS("$texto: ${e.titulo}")}")
            lineas.add("TRIGGER:$disparo")
            lineas.add("END:VALARM")
        }
        lineas.add("END:VEVENT")
    }
    lineas.add("END:VCALENDAR")
    return lineas.joinToString("\r\n") { plegar(it) }
}

/** Codificación de `URLSearchParams` (application/x-www-form-urlencoded): espacio → «+», `*-._` y alfanuméricos sin cambio. */
private fun codificarFormulario(s: String): String {
    val sb = StringBuilder()
    for (b in s.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        val ch = c.toChar()
        when {
            ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '*' || ch == '-' || ch == '.' || ch == '_' -> sb.append(ch)
            ch == ' ' -> sb.append('+')
            else -> {
                sb.append('%')
                sb.append("0123456789ABCDEF"[c shr 4])
                sb.append("0123456789ABCDEF"[c and 0xF])
            }
        }
    }
    return sb.toString()
}

/** Enlace de plantilla de Google Calendar (RF-29). */
fun enlaceGoogleCalendar(e: EventoAgenda): String {
    val base = sinGuiones(e.fecha)
    val fechas = if (!e.hora.isNullOrEmpty()) {
        val (h, m) = partesHora(e.hora)
        val ini = "${base}T${dos(h)}${dos(m)}00"
        val fin = "${base}T${dos(minOf(h + 1, 23))}${dos(m)}00"
        "$ini/$fin"
    } else "$base/${sinGuiones(sumarDias(e.fecha, 1))}"
    val p = arrayListOf("action" to "TEMPLATE", "text" to e.titulo, "dates" to fechas, "ctz" to "America/Lima")
    if (!e.descripcion.isNullOrEmpty()) p.add("details" to e.descripcion)
    if (!e.lugar.isNullOrEmpty()) p.add("location" to e.lugar)
    return "https://calendar.google.com/calendar/render?" + p.joinToString("&") { (k, v) -> "${codificarFormulario(k)}=${codificarFormulario(v)}" }
}

private val RE_ESPECIAL_CSV = Regex("[\",\n;]")

/** CSV compatible con Excel (BOM UTF-8 y separador coma). */
fun generarCSV(filas: List<Map<String, Any?>>): String {
    if (filas.isEmpty()) return ""
    val cols = filas[0].keys.toList()
    fun celda(v: Any?): String {
        val s = if (v == null) "" else textoJs(v)
        return if (RE_ESPECIAL_CSV.containsMatchIn(s)) "\"${s.replace("\"", "\"\"")}\"" else s
    }
    return "﻿" + (listOf(cols.joinToString(",")) + filas.map { f -> cols.joinToString(",") { c -> celda(f[c]) } }).joinToString("\r\n")
}
