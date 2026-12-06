package pe.expedita.domain.plazos

import kotlinx.datetime.LocalDate
import pe.expedita.domain.shared.diaSemana
import pe.expedita.domain.shared.sumarDias

/** Calendario judicial: sábados, domingos, feriados y días inhábiles configurados no cuentan. */
class CalendarioHabil(
    feriados: List<Feriado>,
    diasInhabilesExtra: List<LocalDate> = emptyList(),
) {
    private val inhabiles = HashMap<LocalDate, String>()

    /** Resultados ya calculados: «hoy» se repite en casi todas las consultas */
    private val memo = HashMap<Pair<LocalDate, LocalDate>, Int>()

    init {
        for (f in feriados) inhabiles[f.fecha] = f.nombre
        for (d in diasInhabilesExtra) if (d !in inhabiles) inhabiles[d] = "Día inhábil"
    }

    fun esHabil(fecha: LocalDate): Boolean {
        val dow = diaSemana(fecha)
        return dow != 0 && dow != 6 && fecha !in inhabiles
    }

    /** Nombre del feriado o día inhábil, si lo es. */
    fun motivoInhabil(fecha: LocalDate): String? = inhabiles[fecha]

    /** Avanza [n] días hábiles contando desde el día siguiente a [desde]. */
    fun sumarHabiles(desde: LocalDate, n: Int): LocalDate {
        var fecha = desde
        var contados = 0
        while (contados < n) {
            fecha = sumarDias(fecha, 1)
            if (esHabil(fecha)) contados++
        }
        return fecha
    }

    /** Días hábiles entre [desde] (excluido) y [hasta] (incluido). Negativo si [hasta] es anterior. */
    fun habilesEntre(desde: LocalDate, hasta: LocalDate): Int {
        if (desde == hasta) return 0
        val clave = desde to hasta
        memo[clave]?.let { return it }
        if (memo.size > 20000) memo.clear()
        val signo = if (hasta > desde) 1 else -1
        var fecha = desde
        var n = 0
        while (fecha != hasta) {
            fecha = sumarDias(fecha, signo)
            if (esHabil(fecha)) n++
        }
        memo[clave] = n * signo
        return n * signo
    }
}
