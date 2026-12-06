package pe.expedita.domain.plazos

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pe.expedita.domain.shared.quitarTildes

/**
 * Catálogo de vías procesales, etapas y plazos (Perú).
 * Fuente: anexo A del documento de traspaso. ES REFERENCIAL: falta verificación
 * jurídica contra el texto vigente (pendiente n.º 19). Cada organización podrá
 * sobrescribirlo desde la base de datos.
 */

@Serializable
enum class ViaId(val id: String) {
    @SerialName("civ-con") CIV_CON("civ-con"),
    @SerialName("civ-abr") CIV_ABR("civ-abr"),
    @SerialName("civ-sum") CIV_SUM("civ-sum"),
    @SerialName("civ-eje") CIV_EJE("civ-eje"),
    @SerialName("fam-ali") FAM_ALI("fam-ali"),
    @SerialName("lab-ord") LAB_ORD("lab-ord"),
    @SerialName("lab-abr") LAB_ABR("lab-abr"),
    @SerialName("cont-adm") CONT_ADM("cont-adm"),
    @SerialName("pen-ncpp") PEN_NCPP("pen-ncpp"),
    @SerialName("otra") OTRA("otra");

    companion object {
        fun deId(id: String): ViaId? = entries.firstOrNull { it.id == id }
    }
}

@Serializable
enum class UnidadPlazo(val valor: String) {
    @SerialName("habiles") HABILES("habiles"),
    @SerialName("naturales") NATURALES("naturales"),
}

/** Quién debe actuar: la parte (nosotros) o el órgano (sirve para saber cuándo pedir impulso). */
@Serializable
enum class ObligadoPlazo(val valor: String) {
    @SerialName("parte") PARTE("parte"),
    @SerialName("juzgado") JUZGADO("juzgado"),
    @SerialName("fiscalia") FISCALIA("fiscalia"),
}

data class Via(
    val id: ViaId,
    val nombre: String,
    val etapas: List<String>,
    /** Aplica abandono del CPC art. 346 */
    val abandono: Boolean,
)

data class ActoPlazo(
    val id: String,
    val via: ViaId,
    val nombre: String,
    val dias: Int,
    val unidad: UnidadPlazo,
    val obligado: ObligadoPlazo,
    val norma: String,
)

const val ETAPA_ARCHIVADO = "Archivado"

private val ETAPAS_CIVIL_CON = listOf(
    "Postulatoria",
    "Saneamiento procesal",
    "Fijación de puntos controvertidos",
    "Probatoria",
    "Alegatos",
    "Sentencia",
    "Impugnación",
    "Segunda instancia",
    "Casación",
    "Ejecución",
)
private val ETAPAS_SUMARISIMO =
    listOf("Postulatoria", "Audiencia única", "Sentencia", "Impugnación", "Segunda instancia", "Ejecución")

val VIAS: Map<ViaId, Via> = listOf(
    Via(ViaId.CIV_CON, "Civil · Conocimiento", ETAPAS_CIVIL_CON, true),
    Via(ViaId.CIV_ABR, "Civil · Abreviado", ETAPAS_CIVIL_CON, true),
    Via(ViaId.CIV_SUM, "Civil · Sumarísimo", ETAPAS_SUMARISIMO, true),
    Via(
        ViaId.CIV_EJE,
        "Civil · Ejecutivo / único de ejecución",
        listOf("Mandato ejecutivo", "Contradicción", "Auto que resuelve la contradicción", "Impugnación", "Ejecución forzada"),
        true,
    ),
    Via(ViaId.FAM_ALI, "Familia · Alimentos (proceso único)", ETAPAS_SUMARISIMO, false),
    Via(
        ViaId.LAB_ORD,
        "Laboral NLPT · Ordinario",
        listOf(
            "Postulatoria",
            "Audiencia de conciliación",
            "Audiencia de juzgamiento",
            "Sentencia",
            "Impugnación",
            "Segunda instancia",
            "Casación",
            "Ejecución",
        ),
        false,
    ),
    Via(
        ViaId.LAB_ABR,
        "Laboral NLPT · Abreviado",
        listOf("Postulatoria", "Contestación", "Audiencia única", "Sentencia", "Impugnación", "Segunda instancia", "Ejecución"),
        false,
    ),
    Via(
        ViaId.CONT_ADM,
        "Contencioso administrativo",
        listOf(
            "Postulatoria",
            "Contestación",
            "Saneamiento procesal",
            "Dictamen fiscal",
            "Sentencia",
            "Impugnación",
            "Segunda instancia",
            "Casación",
            "Ejecución",
        ),
        true,
    ),
    Via(
        ViaId.PEN_NCPP,
        "Penal · NCPP",
        listOf(
            "Diligencias preliminares",
            "Investigación preparatoria",
            "Etapa intermedia",
            "Juicio oral",
            "Sentencia",
            "Impugnación",
            "Ejecución",
        ),
        false,
    ),
    Via(ViaId.OTRA, "Otra", listOf("En trámite", "Sentencia", "Impugnación", "Ejecución"), false),
).associateBy { it.id }

private class FilaActo(
    val via: ViaId,
    val nombre: String,
    val dias: Int,
    val norma: String,
    val obligado: ObligadoPlazo = ObligadoPlazo.PARTE,
    val unidad: UnidadPlazo = UnidadPlazo.HABILES,
)

private val FILAS: List<FilaActo> = listOf(
    FilaActo(ViaId.CIV_CON, "Contestar la demanda / reconvenir", 30, "CPC art. 478"),
    FilaActo(ViaId.CIV_CON, "Excepciones o defensas previas", 10, "CPC art. 478"),
    FilaActo(ViaId.CIV_CON, "Absolver excepciones", 10, "CPC art. 478"),
    FilaActo(ViaId.CIV_CON, "Tachas u oposiciones", 5, "CPC art. 478"),
    FilaActo(ViaId.CIV_CON, "Absolver reconvención", 30, "CPC art. 478"),
    FilaActo(ViaId.CIV_CON, "Subsanar inadmisibilidad (máximo)", 10, "CPC art. 426"),
    FilaActo(ViaId.CIV_CON, "Apelar la sentencia", 10, "CPC art. 478"),
    FilaActo(ViaId.CIV_CON, "Apelar un auto", 3, "CPC art. 376"),
    FilaActo(ViaId.CIV_CON, "Reposición", 3, "CPC art. 363"),
    FilaActo(ViaId.CIV_CON, "Casación", 10, "CPC art. 387"),
    FilaActo(ViaId.CIV_CON, "Audiencia de pruebas", 50, "CPC art. 478", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.CIV_CON, "Expedir sentencia", 50, "CPC art. 478", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.CIV_ABR, "Contestar / reconvenir", 10, "CPC art. 491"),
    FilaActo(ViaId.CIV_ABR, "Excepciones o defensas previas", 5, "CPC art. 491"),
    FilaActo(ViaId.CIV_ABR, "Absolver excepciones", 5, "CPC art. 491"),
    FilaActo(ViaId.CIV_ABR, "Tachas u oposiciones", 3, "CPC art. 491"),
    FilaActo(ViaId.CIV_ABR, "Absolver reconvención", 10, "CPC art. 491"),
    FilaActo(ViaId.CIV_ABR, "Apelar la sentencia", 5, "CPC art. 491"),
    FilaActo(ViaId.CIV_ABR, "Apelar un auto", 3, "CPC art. 376"),
    FilaActo(ViaId.CIV_ABR, "Reposición", 3, "CPC art. 363"),
    FilaActo(ViaId.CIV_ABR, "Casación", 10, "CPC art. 387"),
    FilaActo(ViaId.CIV_ABR, "Expedir sentencia", 25, "CPC art. 491", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.CIV_SUM, "Contestar (con excepciones y tachas)", 5, "CPC art. 554"),
    FilaActo(ViaId.CIV_SUM, "Audiencia única (desde la contestación)", 10, "CPC art. 554", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.CIV_SUM, "Apelar la sentencia", 3, "CPC art. 556"),
    FilaActo(ViaId.CIV_SUM, "Apelar un auto", 3, "CPC art. 376"),
    FilaActo(ViaId.CIV_SUM, "Casación", 10, "CPC art. 387"),
    FilaActo(ViaId.CIV_EJE, "Formular contradicción", 5, "CPC art. 690-D"),
    FilaActo(ViaId.CIV_EJE, "Absolver contradicción", 3, "CPC art. 690-E"),
    FilaActo(ViaId.CIV_EJE, "Apelar el auto final", 3, "CPC art. 691"),
    FilaActo(ViaId.CIV_EJE, "Resolver contradicción", 5, "CPC art. 690-E", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.FAM_ALI, "Contestar la demanda", 5, "CNA, proceso único"),
    FilaActo(ViaId.FAM_ALI, "Audiencia única", 10, "CNA, proceso único", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.FAM_ALI, "Apelar la sentencia", 3, "CNA, proceso único"),
    FilaActo(ViaId.LAB_ORD, "Subsanar la demanda", 5, "NLPT art. 17"),
    FilaActo(ViaId.LAB_ORD, "Audiencia de conciliación (desde la admisión)", 30, "NLPT art. 42", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.LAB_ORD, "Audiencia de juzgamiento (desde la conciliación)", 30, "NLPT art. 43", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.LAB_ORD, "Sentencia diferida", 5, "NLPT art. 47", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.LAB_ORD, "Apelar la sentencia", 5, "NLPT art. 32"),
    FilaActo(ViaId.LAB_ORD, "Casación", 10, "NLPT art. 35"),
    FilaActo(ViaId.LAB_ABR, "Subsanar la demanda", 5, "NLPT art. 17"),
    FilaActo(ViaId.LAB_ABR, "Contestar la demanda", 10, "NLPT art. 48"),
    FilaActo(ViaId.LAB_ABR, "Audiencia única (desde la admisión)", 30, "NLPT art. 48", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.LAB_ABR, "Apelar la sentencia", 5, "NLPT art. 32"),
    FilaActo(ViaId.LAB_ABR, "Casación", 10, "NLPT art. 35"),
    FilaActo(ViaId.CONT_ADM, "Excepciones o defensas previas", 5, "TUO Ley 27584 art. 28"),
    FilaActo(ViaId.CONT_ADM, "Contestar la demanda", 10, "TUO Ley 27584 art. 28"),
    FilaActo(ViaId.CONT_ADM, "Dictamen fiscal", 15, "TUO Ley 27584 art. 28", ObligadoPlazo.FISCALIA),
    FilaActo(ViaId.CONT_ADM, "Expedir sentencia", 15, "TUO Ley 27584 art. 28", ObligadoPlazo.JUZGADO),
    FilaActo(ViaId.CONT_ADM, "Apelar la sentencia", 5, "TUO Ley 27584 art. 28"),
    FilaActo(ViaId.CONT_ADM, "Casación", 10, "CPC art. 387"),
    FilaActo(ViaId.PEN_NCPP, "Absolver la acusación (control)", 10, "NCPP art. 350"),
    FilaActo(ViaId.PEN_NCPP, "Apelar la sentencia", 5, "NCPP art. 414.1.b"),
    FilaActo(ViaId.PEN_NCPP, "Apelar un auto", 3, "NCPP art. 414.1.c"),
    FilaActo(ViaId.PEN_NCPP, "Reposición", 2, "NCPP art. 414.1.d"),
    FilaActo(ViaId.PEN_NCPP, "Casación", 10, "NCPP art. 414.1.a"),
    FilaActo(ViaId.PEN_NCPP, "Investigación preparatoria", 120, "NCPP art. 342.1", ObligadoPlazo.FISCALIA, UnidadPlazo.NATURALES),
    FilaActo(ViaId.OTRA, "Apelar un auto", 3, "CPC art. 376"),
    FilaActo(ViaId.OTRA, "Reposición", 3, "CPC art. 363"),
)

private val RE_NO_ALFANUM = Regex("[^a-z0-9]+")
private val RE_GUION_EXTREMO = Regex("^-|-$")

private fun slug(s: String): String =
    quitarTildes(s).lowercase().replace(RE_NO_ALFANUM, "-").replace(RE_GUION_EXTREMO, "")

val ACTOS: List<ActoPlazo> = FILAS.map { f ->
    ActoPlazo(
        id = "${f.via.id}:${slug(f.nombre)}",
        via = f.via,
        nombre = f.nombre,
        dias = f.dias,
        unidad = f.unidad,
        obligado = f.obligado,
        norma = f.norma,
    )
}

fun actosDeVia(via: ViaId): List<ActoPlazo> = ACTOS.filter { it.via == via }

fun buscarActo(id: String): ActoPlazo? = ACTOS.firstOrNull { it.id == id }

/** Vía por defecto según la especialidad del número de expediente. */
fun viaPorEspecialidad(especialidad: String): ViaId = when (especialidad.uppercase()) {
    "LA" -> ViaId.LAB_ORD
    "CA" -> ViaId.CONT_ADM
    "PE" -> ViaId.PEN_NCPP
    "CI", "CO" -> ViaId.CIV_CON
    else -> ViaId.OTRA
}

fun esViaId(v: String): Boolean = ViaId.deId(v) != null

/** Sugerencia fija de impulso según la etapa (se muestra sin IA). */
val SUGERENCIA_POR_ETAPA: Map<String, String> = mapOf(
    "Postulatoria" to "Verificar calificación o admisión de la demanda; si demora, presentar escrito de impulso.",
    "Contestación" to "Verificar si se contestó; si venció el plazo, pedir que se declare rebeldía.",
    "Saneamiento procesal" to "Solicitar que se expida el auto de saneamiento.",
    "Fijación de puntos controvertidos" to "Solicitar que se fijen puntos controvertidos y se admitan medios probatorios.",
    "Probatoria" to "Solicitar programación de la audiencia de pruebas.",
    "Alegatos" to "Presentar alegatos y pedir que se expida sentencia.",
    "Audiencia de conciliación" to "Confirmar fecha de la audiencia de conciliación; si no está programada, solicitarla.",
    "Audiencia de juzgamiento" to "Confirmar fecha de la audiencia de juzgamiento; si no está programada, solicitarla.",
    "Audiencia única" to "Confirmar o solicitar la programación de la audiencia única.",
    "Dictamen fiscal" to "Si venció el plazo del dictamen, pedir que se remitan los autos o se prescinda de él.",
    "Sentencia" to "Si venció el plazo para sentenciar, presentar pedido de sentencia.",
    "Impugnación" to "Verificar concesión de la apelación; si demora, solicitar elevación de autos al superior.",
    "Segunda instancia" to "Revisar programación de la vista de la causa e informe oral.",
    "Casación" to "Revisar en el CEJ el estado del recurso de casación.",
    "Ejecución" to "Solicitar requerimiento de cumplimiento bajo apercibimiento.",
    "Ejecución forzada" to "Solicitar requerimiento de cumplimiento bajo apercibimiento.",
    "Mandato ejecutivo" to "Verificar notificación del mandato ejecutivo al demandado.",
    "Contradicción" to "Verificar si se formuló contradicción y absolverla.",
    "Auto que resuelve la contradicción" to "Si demora, pedir que se resuelva la contradicción.",
    "Diligencias preliminares" to "Revisar avance de las diligencias con la fiscalía.",
    "Investigación preparatoria" to "Controlar el plazo de investigación preparatoria.",
    "Etapa intermedia" to "Preparar la absolución de la acusación.",
    "Juicio oral" to "Preparar la estrategia del juicio oral.",
    "En trámite" to "Revisar el CEJ y presentar escrito de impulso si no hay movimiento.",
)
