package pe.expedita.domain.shared

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Fechas de calendario sin hora. En el modelo se usa [LocalDate] (se serializa como `AAAA-MM-DD`);
 * aquí viven los ayudantes de texto ISO y de aritmética de días.
 * No hay zonas horarias de por medio: los días se cuentan sobre el calendario, no sobre instantes.
 */

private val RE_FECHA = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

/** Equivale a `esFechaISO` del TS: formato `AAAA-MM-DD` y fecha real (no 2026-02-30). */
fun esFechaISO(valor: String): Boolean = parsearFechaISO(valor) != null

/** Convierte `AAAA-MM-DD` a [LocalDate]; null si el formato o la fecha no son válidos. */
fun parsearFechaISO(valor: String): LocalDate? {
    if (!RE_FECHA.matches(valor)) return null
    val anio = valor.substring(0, 4).toInt()
    // En el TS los años 0000-0099 se desplazan a 19xx al usar Date.UTC, por lo que nunca son válidos.
    if (anio < 100) return null
    return try {
        LocalDate(anio, valor.substring(5, 7).toInt(), valor.substring(8, 10).toInt())
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** `aDate` del TS: lanza si el texto no es una fecha ISO válida. */
fun aFecha(texto: String): LocalDate =
    parsearFechaISO(texto) ?: throw IllegalArgumentException("Fecha inválida: $texto")

fun aISO(fecha: LocalDate): String = fecha.toString()

fun sumarDias(fecha: LocalDate, dias: Int): LocalDate = LocalDate.fromEpochDays(fecha.toEpochDays() + dias)

/** Días naturales de [desde] a [hasta] (positivo si [hasta] es posterior). */
fun diferenciaDias(desde: LocalDate, hasta: LocalDate): Int = (hasta.toEpochDays() - desde.toEpochDays()).toInt()

/** 0 = domingo … 6 = sábado */
fun diaSemana(fecha: LocalDate): Int = if (fecha.dayOfWeek == DayOfWeek.SUNDAY) 0 else fecha.dayOfWeek.ordinal + 1

/** Fecha de hoy en Lima (UTC−5, sin horario de verano). */
fun hoyEnLima(ahora: Instant = Clock.System.now()): LocalDate =
    (ahora - 5.hours).toLocalDateTime(TimeZone.UTC).date
