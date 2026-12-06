package pe.expedita.ui

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import pe.expedita.domain.Expediente
import pe.expedita.domain.shared.parsearFechaISO

/** Formato de fechas, montos y textos (src/ui/formato.ts y fechaCorta de base.tsx), en español de Perú. */

private val MESES_CORTOS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "set", "oct", "nov", "dic")
private val MESES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)
private val DIAS_CORTOS = listOf("dom", "lun", "mar", "mié", "jue", "vie", "sáb")
private val DIAS = listOf("domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado")

private fun indiceDia(f: LocalDate): Int = if (f.dayOfWeek == DayOfWeek.SUNDAY) 0 else f.dayOfWeek.ordinal + 1

private fun String.mayuscula() = replaceFirstChar { it.uppercase() }

/** «05 nov 2026»; «—» si no hay fecha. */
fun fecha(f: LocalDate?): String =
    if (f == null) "—" else "${f.day.toString().padStart(2, '0')} ${MESES_CORTOS[f.month.ordinal]} ${f.year}"

/** «Jueves, 5 de noviembre». */
fun fechaLarga(f: LocalDate): String = "${DIAS[indiceDia(f)]}, ${f.day} de ${MESES[f.month.ordinal]}".mayuscula()

/** «Noviembre de 2026». */
fun mes(f: LocalDate): String = "${MESES[f.month.ordinal]} de ${f.year}".mayuscula()

/** «jue 5 nov». */
fun fechaCorta(f: LocalDate): String = "${DIAS_CORTOS[indiceDia(f)]} ${f.day} ${MESES_CORTOS[f.month.ordinal]}"

/** «5 nov» (sin el día de la semana). */
fun fechaMuyCorta(f: LocalDate): String = "${f.day} ${MESES_CORTOS[f.month.ordinal]}"

fun soles(n: Double?): String {
    if (n == null) return "—"
    val centimos = kotlin.math.round(kotlin.math.abs(n) * 100).toLong()
    val enteros = (centimos / 100).toString().reversed().chunked(3).joinToString(",").reversed()
    return "${if (n < 0) "-" else ""}S/ $enteros.${(centimos % 100).toString().padStart(2, '0')}"
}

fun etiquetaExp(e: Expediente?): String =
    if (e == null) "—" else "${if (!e.codigo.isNullOrEmpty()) "${e.codigo} · " else ""}${e.numero}"

fun partes(e: Expediente): String {
    val cliente = e.cliente?.ifEmpty { null } ?: e.demandante?.ifEmpty { null } ?: "Cliente sin registrar"
    return "$cliente${if (!e.demandado.isNullOrEmpty()) " vs. ${e.demandado}" else ""}"
}

fun plural(n: Int, uno: String, varios: String) = "$n ${if (n == 1) uno else varios}"

/** Fecha escrita por la persona (AAAA-MM-DD) → fecha válida o null. */
fun leerFecha(texto: String): LocalDate? = parsearFechaISO(texto.trim())
