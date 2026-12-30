package pe.expedita.domain.guia

import kotlinx.datetime.LocalDate

/**
 * Guía de primeros pasos: qué falta para que el estudio use Expedita completo.
 * Cada paso se marca solo cuando se detecta en los datos; los que no se pueden detectar
 * (p. ej. instalar un script de Google) se marcan a mano.
 */
enum class PasoId(val id: String) {
    CLAVE("clave"),
    EQUIPO("equipo"),
    IMPORTAR("importar"),
    PLAZOS("plazos"),
    MEMBRETE("membrete"),
    SINOE("sinoe"),
    RECORDATORIO("recordatorio"),
    DRIVE("drive"),
    CALENDARIO("calendario"),
    PRIMERA_ACCION("primera-accion"),
    RECORRIDO("recorrido"),
}

data class ConfigGuia(
    val membreteTitulo: String? = null,
    /** Hay avisos del SINOE entrando solos */
    val sinoe: Boolean = false,
    val driveUrl: String? = null,
    val diasInhabiles: List<LocalDate>? = null,
)

data class EstadoParaGuia(
    val esAdmin: Boolean,
    val expedientes: Int,
    /** Personas del equipo (incluida quien mira) */
    val miembros: Int,
    val invitaciones: Int,
    /** Acciones registradas por esta persona */
    val accionesPropias: Int,
    val claveDefinida: Boolean,
    val config: ConfigGuia = ConfigGuia(),
    /** Pasos marcados a mano (por su id de texto) */
    val marcados: Set<String> = emptySet(),
)

data class PasoGuia(
    val id: PasoId,
    val hecho: Boolean,
    /** Se detecta en los datos (no hace falta marcarlo a mano) */
    val automatico: Boolean,
    val opcional: Boolean,
)

fun pasosDeLaGuia(s: EstadoParaGuia): List<PasoGuia> {
    fun p(id: PasoId, detectado: Boolean?, opcional: Boolean = false) = PasoGuia(
        id = id,
        hecho = detectado == true || id.id in s.marcados,
        automatico = detectado != null,
        opcional = opcional,
    )
    val comunes = listOf(
        p(PasoId.CLAVE, s.claveDefinida),
        p(PasoId.CALENDARIO, null, true),
        p(PasoId.PRIMERA_ACCION, s.accionesPropias > 0),
        p(PasoId.RECORRIDO, null, true),
    )
    if (!s.esAdmin) return comunes
    return listOf(
        p(PasoId.CLAVE, s.claveDefinida),
        p(PasoId.IMPORTAR, s.expedientes > 0),
        p(PasoId.EQUIPO, s.miembros > 1 || s.invitaciones > 0),
        p(PasoId.PLAZOS, if ((s.config.diasInhabiles?.size ?: 0) > 0) true else null),
        p(PasoId.MEMBRETE, !s.config.membreteTitulo?.trim().isNullOrEmpty()),
        p(PasoId.SINOE, s.config.sinoe, true),
        p(PasoId.RECORDATORIO, null, true),
        p(PasoId.DRIVE, !s.config.driveUrl.isNullOrEmpty(), true),
        p(PasoId.CALENDARIO, null, true),
        p(PasoId.PRIMERA_ACCION, s.accionesPropias > 0),
        p(PasoId.RECORRIDO, null, true),
    )
}

data class Progreso(val hechos: Int, val total: Int, val completo: Boolean)

fun progreso(pasos: List<PasoGuia>): Progreso {
    val hechos = pasos.count { it.hecho }
    // La guía se da por terminada cuando están todos los obligatorios
    val completo = pasos.all { it.hecho || it.opcional }
    return Progreso(hechos, pasos.size, completo)
}

/** Primer paso sin hacer, empezando por los obligatorios */
fun siguientePaso(pasos: List<PasoGuia>): PasoGuia? =
    pasos.firstOrNull { !it.hecho && !it.opcional } ?: pasos.firstOrNull { !it.hecho }
