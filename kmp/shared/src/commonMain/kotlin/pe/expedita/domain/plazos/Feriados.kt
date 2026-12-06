package pe.expedita.domain.plazos

import kotlinx.datetime.LocalDate
import pe.expedita.domain.shared.sumarDias

data class Feriado(val fecha: LocalDate, val nombre: String)

/** Domingo de Pascua (algoritmo anónimo gregoriano, Meeus/Jones/Butcher) */
fun domingoDePascua(a: Int): LocalDate {
    val b = a % 19
    val c = a / 100
    val d = a % 100
    val e = c / 4
    val f = c % 4
    val g = (c + 8) / 25
    val h = (c - g + 1) / 3
    val i = (19 * b + c - e - h + 15) % 30
    val k = d / 4
    val l = d % 4
    val m = (32 + 2 * f + 2 * k - i - l) % 7
    val n = (b + 11 * i + 22 * m) / 451
    val mes = (i + m - 7 * n + 114) / 31
    val dia = ((i + m - 7 * n + 114) % 31) + 1
    return LocalDate(a, mes, dia)
}

/** Feriados nacionales de un año (Jueves y Viernes Santo se calculan desde la Pascua). */
fun feriadosDelAnio(a: Int): List<Feriado> {
    val pascua = domingoDePascua(a)
    fun f(mes: Int, dia: Int, nombre: String) = Feriado(LocalDate(a, mes, dia), nombre)
    return listOf(
        f(1, 1, "Año Nuevo"),
        Feriado(sumarDias(pascua, -3), "Jueves Santo"),
        Feriado(sumarDias(pascua, -2), "Viernes Santo"),
        f(5, 1, "Día del Trabajo"),
        f(6, 7, "Batalla de Arica y Día de la Bandera"),
        f(6, 29, "San Pedro y San Pablo"),
        f(7, 23, "Día de la Fuerza Aérea del Perú"),
        f(7, 28, "Fiestas Patrias"),
        f(7, 29, "Fiestas Patrias"),
        f(8, 6, "Batalla de Junín"),
        f(8, 30, "Santa Rosa de Lima"),
        f(10, 8, "Combate de Angamos"),
        f(11, 1, "Todos los Santos"),
        f(12, 8, "Inmaculada Concepción"),
        f(12, 9, "Batalla de Ayacucho"),
        f(12, 25, "Navidad"),
    )
}

/**
 * Feriados nacionales (anexo B), calculados para varios años: ya no hay que agregarlos cada año.
 * Los feriados extraordinarios que declare el Gobierno se guardan en la tabla `feriados` y se suman a estos.
 * Los días no laborables del Poder Judicial o de cada corte se configuran por organización.
 */
val FERIADOS_NACIONALES: List<Feriado> = (0 until 15).flatMap { feriadosDelAnio(2024 + it) }

/** Une listas de feriados sin repetir fechas (gana el primero). */
fun unirFeriados(vararg listas: List<Feriado>): List<Feriado> {
    val m = LinkedHashMap<LocalDate, Feriado>()
    for (l in listas) for (f in l) if (f.fecha !in m) m[f.fecha] = f
    return m.values.sortedBy { it.fecha }
}
