package pe.expedita.domain.agenda

import kotlinx.datetime.LocalDate
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.shared.compararEs
import pe.expedita.domain.shared.diferenciaDias

data class Seguimiento(
    /** Qué hacer después */
    val proxima: String,
    /** En cuántos días hábiles desde la acción */
    val dias: Int,
)

/**
 * Seguimiento habitual tras cada tipo de acción: lo que un procurador anotaría a mano.
 * Es una propuesta; el usuario puede cambiarla o quitarla antes de guardar.
 */
val SEGUIMIENTO_POR_TIPO: Map<TipoAccion, Seguimiento> = mapOf(
    TipoAccion.ESCRITO_DE_IMPULSO to Seguimiento("Revisar si el juzgado proveyó el escrito", 5),
    TipoAccion.PEDIDO_DE_SENTENCIA to Seguimiento("Revisar en el CEJ si se expidió la resolución", 10),
    TipoAccion.CONTESTACION_DE_DEMANDA to Seguimiento("Revisar si se tuvo por contestada la demanda", 5),
    TipoAccion.ABSOLUCION_DE_TRASLADO to Seguimiento("Revisar si se proveyó la absolución", 5),
    TipoAccion.SUBSANACION to Seguimiento("Revisar si se admitió tras la subsanación", 5),
    TipoAccion.APELACION_RECURSO to Seguimiento("Revisar si se concedió la apelación", 10),
    TipoAccion.APERSONAMIENTO to Seguimiento("Revisar si se tuvo por apersonado y se fijó la casilla", 5),
    TipoAccion.ALEGATOS to Seguimiento("Revisar en el CEJ si se expidió sentencia", 10),
    TipoAccion.VISITA_AL_DESPACHO to Seguimiento("Verificar que se cumplió lo conversado con el especialista", 3),
    TipoAccion.LLAMADA_O_CORREO to Seguimiento("Verificar la respuesta del juzgado", 3),
    TipoAccion.PAGO_DE_ARANCEL to Seguimiento("Presentar el comprobante del arancel", 1),
)

/** Frases frecuentes por tipo, para no escribir lo mismo cada vez. */
val FRASES_POR_TIPO: Map<TipoAccion, List<String>> = mapOf(
    TipoAccion.ESCRITO_DE_IMPULSO to listOf(
        "Se presentó escrito solicitando se provea lo pendiente.",
        "Se presentó escrito solicitando se notifique la resolución.",
    ),
    TipoAccion.PEDIDO_DE_SENTENCIA to listOf(
        "Se presentó escrito solicitando se expida sentencia.",
        "Se solicitó se emita pronunciamiento sobre lo pendiente.",
    ),
    TipoAccion.REVISION_EN_CEJ to listOf("Revisión en CEJ: sin novedad.", "Revisión en CEJ: hay resolución nueva pendiente de notificar."),
    TipoAccion.REVISION_DE_CASILLA to listOf(
        "Revisión de casilla: sin notificaciones nuevas.",
        "Revisión de casilla: se descargó notificación nueva.",
    ),
    TipoAccion.VISITA_AL_DESPACHO to listOf(
        "Se visitó el despacho; el especialista indicó que el expediente está en trámite.",
        "Se visitó el despacho; el expediente está para resolver.",
    ),
    TipoAccion.LLAMADA_O_CORREO to listOf(
        "Se llamó al juzgado; indicaron que el expediente está en despacho.",
        "Se envió correo al juzgado solicitando información.",
    ),
    TipoAccion.APERSONAMIENTO to listOf("Se presentó escrito de apersonamiento y se fijó casilla electrónica."),
    TipoAccion.ALEGATOS to listOf("Se presentaron alegatos por escrito."),
    TipoAccion.PAGO_DE_ARANCEL to listOf("Se pagó el arancel judicial."),
)

data class PropuestaSeguimiento(val proxima: String, val proximaFecha: LocalDate, val dias: Int)

/** Propuesta de próxima acción con su fecha calculada en días hábiles. */
fun proponerSeguimiento(tipo: TipoAccion, fecha: LocalDate, cal: CalendarioHabil): PropuestaSeguimiento? {
    val s = SEGUIMIENTO_POR_TIPO[tipo] ?: return null
    return PropuestaSeguimiento(s.proxima, cal.sumarHabiles(fecha, s.dias), s.dias)
}

// ---------- Ronda de revisión en el CEJ ----------

data class ItemRonda(
    val exp: Expediente,
    /** Días desde la última revisión; null si nunca se revisó */
    val dias: Int? = null,
)

/**
 * Cola de revisión: expedientes activos no revisados en `cadaDias` días, primero los que nunca
 * se revisaron y luego los más antiguos. Archivados y revisados recientemente quedan fuera.
 */
fun colaRonda(expedientes: List<Expediente>, hoy: LocalDate, cadaDias: Int = 7): List<ItemRonda> =
    expedientes
        .filter { it.estado == EstadoExpediente.ACTIVO }
        .map { exp -> ItemRonda(exp, exp.ultimaRevisionCej?.let { diferenciaDias(it, hoy) }) }
        .filter { it.dias == null || it.dias >= cadaDias }
        .sortedWith { a, b ->
            // Los nunca revisados (Infinity en el TS) van primero; luego los más antiguos
            val c = (b.dias ?: Int.MAX_VALUE).compareTo(a.dias ?: Int.MAX_VALUE)
            if (c != 0) c
            else compararEs(a.exp.codigo.takeUnless { it.isNullOrEmpty() } ?: a.exp.numero, b.exp.codigo.takeUnless { it.isNullOrEmpty() } ?: b.exp.numero)
        }

/** URL del buscador público del CEJ (el usuario resuelve el captcha; no se automatiza). */
const val URL_CEJ = "https://cej.pj.gob.pe/cej/forms/busquedaform.html"
