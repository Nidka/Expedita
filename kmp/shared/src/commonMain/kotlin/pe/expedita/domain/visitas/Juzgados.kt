package pe.expedita.domain.visitas

import pe.expedita.domain.Expediente
import pe.expedita.domain.plazos.SUGERENCIA_POR_ETAPA
import pe.expedita.domain.shared.ESPACIO
import pe.expedita.domain.shared.compararEs
import pe.expedita.domain.shared.quitarTildes

/** Distritos que se consideran «juzgados de Lima» para las visitas (supuesto 3). */
val DISTRITOS_LIMA: List<String> = listOf("Lima", "Lima - Sur", "Lima - Este", "Lima - Norte", "Callao", "Puente Piedra - Ventanilla")

fun sinTildes(s: String?): String = quitarTildes(s ?: "").uppercase()

data class JuzgadoAgrupado(
    val clave: String,
    val nombre: String,
    val distrito: String,
)

private val RE_NUM_INICIAL = Regex("^[$ESPACIO]*([0-9]{1,2})")
private val RE_LINCE = Regex("LINCE|SAN ISIDRO")
private val RE_SURCO = Regex("SURCO")
private val RE_ALZAMORA = Regex("ALZAMORA")
private val RE_SALA = Regex("SALA")
private val RE_PAZ = Regex("PAZ")
private val RE_CONSTITUCIONAL = Regex("CONSTITUCIONAL")
private val RE_CIVIL = Regex("CIVIL")
private val RE_TRANSI = Regex("TRANSI")
private val RE_ZONA = Regex("ZONA[$ESPACIO]*0?([0-9]+)")

/**
 * Unifica nombres escritos de distintas formas («18º Juzgado Especializado…», «18° JUZG. DE TRABAJO»)
 * en un mismo juzgado (supuesto 10 del traspaso).
 */
fun juzgadoDe(organo: String?, distrito: String?): JuzgadoAgrupado {
    val s = sinTildes(organo)
    val n = RE_NUM_INICIAL.find(s)?.groupValues?.get(1) ?: ""
    val sede = when {
        RE_LINCE.containsMatchIn(s) -> " · Lince y San Isidro"
        RE_SURCO.containsMatchIn(s) -> " · Surco"
        RE_ALZAMORA.containsMatchIn(s) -> " · Sede Alzamora"
        else -> ""
    }
    val tipo = when {
        RE_SALA.containsMatchIn(s) -> "Sala Laboral"
        RE_PAZ.containsMatchIn(s) -> "Juzgado de Paz Letrado Laboral"
        RE_CONSTITUCIONAL.containsMatchIn(s) -> "Juzgado Constitucional"
        RE_CIVIL.containsMatchIn(s) -> "Juzgado Civil"
        else -> "Juzgado de Trabajo"
    }
    val trans = if (RE_TRANSI.containsMatchIn(s)) " Transitorio" else ""
    val zona = RE_ZONA.find(s)?.groupValues?.get(1)
    val dist = if (distrito.isNullOrEmpty()) "Sin distrito" else distrito
    val nombre =
        "${if (n.isNotEmpty()) "${n.toInt()}.° " else ""}$tipo$trans${if (zona != null) " · Zona " + zona.padStart(2, '0') else ""}$sede"
    return JuzgadoAgrupado(clave = "$dist|$nombre", nombre = nombre, distrito = dist)
}

fun juzgadoDe(e: Expediente): JuzgadoAgrupado = juzgadoDe(e.organo, e.distrito)

private val RE_SOLO_IMPULSO = Regex("^I\\.?P\\.?$", RegexOption.IGNORE_CASE)

fun esSoloImpulso(actuacion: String?): Boolean = actuacion.isNullOrEmpty() || RE_SOLO_IMPULSO.matches(actuacion.trim())

/** Motivo de visita: actuación pendiente concreta, último acto o sugerencia de la etapa. */
fun motivoVisita(e: Expediente): String {
    val partes = ArrayList<String>()
    if (!esSoloImpulso(e.actuacionPendiente)) partes.add(e.actuacionPendiente!!.trim())
    if (!e.ultimoActo.isNullOrEmpty()) {
        partes.add("Último acto: ${e.ultimoActo}${if (e.fechaUltimoActo != null) " (${e.fechaUltimoActo})" else ""}")
    }
    if (partes.isEmpty()) {
        partes.add(e.etapa?.let { SUGERENCIA_POR_ETAPA[it] } ?: "Revisar el estado y pedir que se provea lo pendiente")
    }
    return partes.joinToString(" · ")
}

class GrupoVisita(
    val clave: String,
    val nombre: String,
    val distrito: String,
    val expedientes: MutableList<Expediente> = ArrayList(),
)

private val RE_NO_DIGITO = Regex("[^0-9]")

/** `parseInt(String(c).replace(/\D/g,'')) || 999` */
private fun numCodigo(c: String?): Double = (RE_NO_DIGITO.replace(c ?: "", "").toDoubleOrNull() ?: 0.0).let { if (it == 0.0) 999.0 else it }

fun agruparPorJuzgado(expedientes: List<Expediente>): List<GrupoVisita> {
    val grupos = LinkedHashMap<String, GrupoVisita>()
    for (e in expedientes) {
        val j = juzgadoDe(e)
        val g = grupos.getOrPut(j.clave) { GrupoVisita(j.clave, j.nombre, j.distrito) }
        g.expedientes.add(e)
    }
    for (g in grupos.values) g.expedientes.sortWith(compareBy { numCodigo(it.codigo) })
    return grupos.values.sortedWith { a, b ->
        val c1 = compararEs(a.distrito, b.distrito)
        if (c1 != 0) return@sortedWith c1
        val c2 = b.expedientes.size.compareTo(a.expedientes.size)
        if (c2 != 0) return@sortedWith c2
        compararEs(a.nombre, b.nombre, numerico = true)
    }
}

data class ItemRuta(val codigo: String? = null, val numero: String, val motivo: String)

data class VisitaRuta(
    val juzgado: String,
    val sede: String? = null,
    val responsable: String,
    val items: List<ItemRuta>,
)

/** Texto de la hoja de ruta para WhatsApp (RF-25). */
fun hojaDeRuta(fecha: String, visitas: List<VisitaRuta>): String {
    val lineas = ArrayList<String>()
    lineas.add("*Hoja de ruta · $fecha*")
    for (v in visitas) {
        lineas.add("")
        lineas.add("*${v.juzgado}*${if (!v.sede.isNullOrEmpty()) " — ${v.sede}" else ""} (${v.responsable})")
        for (i in v.items) lineas.add("• ${if (!i.codigo.isNullOrEmpty()) i.codigo + " · " else ""}${i.numero}: ${i.motivo}")
    }
    return lineas.joinToString("\n")
}
