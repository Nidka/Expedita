package pe.expedita.domain.plazos

import kotlinx.datetime.LocalDate
import pe.expedita.domain.shared.sumarDias

data class Computo(
    val notificacion: LocalDate,
    /** Fecha en que surte efecto la notificación */
    val efecto: LocalDate,
    val vencimiento: LocalDate,
    val dias: Int,
    val unidad: UnidadPlazo,
    val norma: String,
    /** Explicación legible, p. ej. para mostrar en el plazo (RNF-13) */
    val detalle: String,
)

/** Datos mínimos de un plazo (equivale a `Pick<ActoPlazo, 'dias' | 'unidad' | 'norma'>`). */
data class PlazoBasico(val dias: Int, val unidad: UnidadPlazo, val norma: String)

fun ActoPlazo.aPlazoBasico() = PlazoBasico(dias, unidad, norma)

/** Días hábiles tras los cuales surte efecto la notificación en casilla electrónica (CPC art. 155-C). */
const val DIAS_EFECTO_CASILLA = 2

fun fechaEfecto(cal: CalendarioHabil, notificacion: LocalDate, casilla: Boolean): LocalDate =
    if (casilla) cal.sumarHabiles(notificacion, DIAS_EFECTO_CASILLA) else notificacion

fun calcularVencimiento(
    cal: CalendarioHabil,
    notificacion: LocalDate,
    plazo: PlazoBasico,
    casilla: Boolean,
): Computo {
    val efecto = fechaEfecto(cal, notificacion, casilla)
    val vencimiento =
        if (plazo.unidad == UnidadPlazo.NATURALES) sumarDias(efecto, plazo.dias) else cal.sumarHabiles(efecto, plazo.dias)
    val unidadTxt = if (plazo.unidad == UnidadPlazo.NATURALES) "días naturales" else "días hábiles"
    val efectoTxt =
        if (casilla) "Notificada por casilla el $notificacion; surte efecto el $efecto (2.º día hábil, CPC art. 155-C)."
        else "Notificada el $notificacion."
    return Computo(
        notificacion = notificacion,
        efecto = efecto,
        vencimiento = vencimiento,
        dias = plazo.dias,
        unidad = plazo.unidad,
        norma = plazo.norma,
        detalle = "$efectoTxt Plazo: ${plazo.dias} $unidadTxt (${plazo.norma}), vence el $vencimiento.",
    )
}

fun calcularVencimiento(cal: CalendarioHabil, notificacion: LocalDate, acto: ActoPlazo, casilla: Boolean): Computo =
    calcularVencimiento(cal, notificacion, acto.aPlazoBasico(), casilla)
