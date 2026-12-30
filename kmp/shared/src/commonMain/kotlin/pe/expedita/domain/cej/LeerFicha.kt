package pe.expedita.domain.cej

import kotlinx.datetime.LocalDate
import pe.expedita.domain.TipoMovimientoCej
import pe.expedita.domain.expediente.extraerNumeroExpediente
import pe.expedita.domain.shared.parsearFechaISO
import pe.expedita.domain.shared.quitarTildes

/** Una actuación del «Seguimiento del Expediente» del CEJ. */
data class MovimientoLeido(
    /** Identifica la actuación dentro del expediente, para no avisar dos veces de lo mismo */
    val huella: String,
    val tipo: TipoMovimientoCej,
    val fecha: LocalDate,
    val acto: String? = null,
    val resolucion: String? = null,
    val sumilla: String? = null,
)

data class FichaCej(
    val numero: String?,
    val organo: String?,
    val especialista: String?,
    val estadoProceso: String?,
    /** Del más reciente al más antiguo */
    val movimientos: List<MovimientoLeido>,
    /** El seguimiento tiene más páginas: al copiar solo viene la visible */
    val masPaginas: Boolean,
)

/** Etiquetas de la ficha, en el orden de los grupos de la expresión regular. Todas cortan el valor anterior, aunque no se usen. */
private enum class Etiqueta(val patron: String, val soloCabecera: Boolean = false) {
    FECHA_RESOLUCION("Fecha de Resoluci[oóOÓ]n"),
    FECHA_INGRESO("Fecha de Ingreso"),
    RESOLUCION("Resoluci[oóOÓ]n"),
    ACTO("Acto"),
    SUMILLA("Sumilla"),
    EXPEDIENTE("Expediente N[°º.]*", true),
    ORGANO("[oóOÓ]rgano Jurisdiccional", true),
    ESPECIALISTA("Especialista Legal", true),
    ESTADO("Estado", true),
    CABECERA(
        "Distrito Judicial|Juez|Fecha de Inicio|Proceso|Observaci[oóOÓ]n|Especialidad|Materia(?:\\(s\\)|s)?|Etapa Procesal|" +
            "Fecha Conclusi[oóOÓ]n|Ubicaci[oóOÓ]n|Motivo Conclusi[oóOÓ]n",
        true,
    ),
    CORTE(
        "Tipo de Notificaci[oóOÓ]n|Fojas|Folios|Prove[iíIÍ]do|Descripci[oóOÓ]n de Usuario|Destinatario|Anexo(?:\\(s\\)|s)?|Fecha de Env[iíIÍ]o|Forma de entrega",
    ),
    ;

    val esFecha get() = this == FECHA_RESOLUCION || this == FECHA_INGRESO
}

// El primer grupo es el espacio previo, que decide si es etiqueta: ver `esEtiqueta`
private val RE_ETIQUETA = Regex("(^|[\\n\\t ]+)(?:${Etiqueta.entries.joinToString("|") { "(${it.patron})" }}) *:", RegexOption.IGNORE_CASE)

// Tras el valor pueden venir las cédulas («NOTIFICACION 2026-0001-JP-LA») o los botones
private val RE_FIN_VALOR = Regex(
    "\\n[ \\t]*(?:NOTIFICACI[oóOÓ]N +[0-9]{4}-[0-9]+|NOTIFICACIONES[ \\t]*(?:\\n|$)|SEGUIMIENTO DEL EXPEDIENTE|PARTES PROCESALES|Descargar\\b|Principal[ \\t]+[0-9]|Ver m[aáAÁ]s\\b)",
    RegexOption.IGNORE_CASE,
)
private val RE_INDICE = Regex("[0-9]{1,4}")

/** Cada actuación empieza con su número en una línea propia; en el reporte impreso va tras la fecha */
private val RE_NUMERO_ACTUACION = Regex("\\n[ \\t]*[0-9]{1,4}[ \\t\\n]*$")
private val RE_NUMERO_TRAS_FECHA = Regex("^[ \\t]*[0-9/]+(?: [0-9]{1,2}:[0-9]{2})?[ \\t]+[0-9]{1,4}[ \\t]*(?:\\n|$)")
private val RE_ICONOS = Regex("[\ue000-\uf8ff]")
private val RE_COLUMNAS = Regex(" {3,}")
private val RE_ORGANO_PARTIDO = Regex("(^|\\n) *([oóOÓ]rgano)\\s+(?!Jurisdiccional)([^\\n]+)\\n *Jurisdiccional *:", RegexOption.IGNORE_CASE)
private val RE_MAS_PAGINAS = Regex("(?:^|\\s)(?:>>|»)(?:\\s|$)")
private val RE_ESPACIOS = Regex("\\s+")
private val RE_GUIONES = Regex("-+")
private val RE_FECHA = Regex("(?:^|[^0-9])([0-9]{1,2})/([0-9]{1,2})/([0-9]{4})(?![0-9])")
private val RE_NO_ALFANUMERICO = Regex("[^a-z0-9]+")

private fun limpiarValor(bruto: String, sigueOtraActuacion: Boolean): String? {
    val fin = RE_FIN_VALOR.find(bruto)?.range?.first ?: bruto.length
    val lineas = bruto.substring(0, fin).split('\n').map { it.trim() }.filterTo(ArrayList()) { it.isNotEmpty() }
    // El número de la actuación siguiente queda pegado al final
    if (sigueOtraActuacion && lineas.isNotEmpty() && RE_INDICE.matches(lineas.last())) lineas.removeAt(lineas.lastIndex)
    val t = lineas.joinToString(" ").replace(RE_ESPACIOS, " ").trim()
    return t.takeIf { it.isNotEmpty() && !RE_GUIONES.matches(it) }
}

private fun fechaPeruana(v: String?): LocalDate? {
    val (dia, mes, anio) = RE_FECHA.find(v ?: return null)?.destructured ?: return null
    return parsearFechaISO("$anio-${mes.padStart(2, '0')}-${dia.padStart(2, '0')}")
}

/**
 * Una etiqueta abre línea o celda. Al copiar un PDF las columnas quedan a un solo espacio: también vale,
 * salvo dentro de una sumilla, donde «Acto:» o «Folios:» son parte del texto.
 */
private fun esEtiqueta(previo: String, etiqueta: Etiqueta, enSeguimiento: Boolean, anterior: Etiqueta?) =
    previo != " " || if (enSeguimiento) anterior != Etiqueta.SUMILLA else etiqueta.soloCabecera

/** Unifica la página web y el reporte impreso, que usa columnas separadas con espacios y parte «Órgano / Jurisdiccional:». */
private fun unificar(texto: String): String =
    texto.replace("\r\n", "\n").replace('\r', '\n').replace('\u000c', '\n').replace('\u00a0', ' ').replace(RE_ICONOS, "").replace(RE_COLUMNAS, "  ").let { t ->
        val m = RE_ORGANO_PARTIDO.find(t) ?: return@let t
        val (inicio, organo, valor) = m.destructured
        t.replaceRange(m.range, "$inicio$organo Jurisdiccional: $valor\n")
    }

/**
 * Resumen corto y estable de un texto (cyrb53). No es criptográfico: solo distingue actuaciones de un expediente.
 * La web React calcula exactamente el mismo valor (`src/domain/cej/leer-ficha.ts`) y ambas comparten la base:
 * si cambia aquí, las actuaciones ya leídas volverían a avisarse como nuevas.
 */
private fun resumir(s: String): String {
    var h1 = 0xdeadbeef.toInt()
    var h2 = 0x41c6ce57
    for (c in s) {
        h1 = (h1 xor c.code) * 2654435761L.toInt()
        h2 = (h2 xor c.code) * 1597334677
    }
    h1 = ((h1 xor (h1 ushr 16)) * 2246822507L.toInt()) xor ((h2 xor (h2 ushr 13)) * 3266489909L.toInt())
    h2 = ((h2 xor (h2 ushr 16)) * 2246822507L.toInt()) xor ((h1 xor (h1 ushr 13)) * 3266489909L.toInt())
    return (4294967296L * (2097151 and h2) + (h1.toLong() and 0xffffffffL)).toString(36)
}

private fun normal(s: String?): String = quitarTildes(s.orEmpty()).lowercase().replace(RE_NO_ALFANUMERICO, " ").trim()

/**
 * Lee el texto de la ficha de un expediente copiado del CEJ (Ctrl+A, Ctrl+C en la página de detalle).
 * No consulta el CEJ: la persona hace la búsqueda, su validación y el captcha.
 */
fun leerFichaCej(texto: String): FichaCej {
    val t = unificar(texto)
    val marcas = ArrayList<Pair<Etiqueta, IntRange>>()
    var enSeguimiento = false
    for (m in RE_ETIQUETA.findAll(t)) {
        val etiqueta = Etiqueta.entries.first { m.groups[it.ordinal + 2] != null }
        if (!esEtiqueta(m.groupValues[1], etiqueta, enSeguimiento, marcas.lastOrNull()?.first)) continue
        enSeguimiento = enSeguimiento || etiqueta.esFecha
        // En el seguimiento, «PROCESO:» o «ESTADO:» al inicio de una línea son parte de la sumilla
        if (!enSeguimiento || !etiqueta.soloCabecera) marcas.add(etiqueta to m.range)
    }

    val cabecera = HashMap<Etiqueta, String>()
    val bloques = ArrayList<Pair<HashMap<Etiqueta, String>, Boolean>>()
    marcas.forEachIndexed { i, (etiqueta, rango) ->
        if (etiqueta.esFecha) {
            val fin = rango.last + 1
            val numerada = RE_NUMERO_ACTUACION.containsMatchIn(t.substring(maxOf(0, rango.first - 40), rango.first)) ||
                RE_NUMERO_TRAS_FECHA.containsMatchIn(t.substring(fin, minOf(t.length, fin + 40)))
            bloques.add(HashMap<Etiqueta, String>() to numerada)
        }
        val siguiente = marcas.getOrNull(i + 1)
        val valor = limpiarValor(t.substring(rango.last + 1, siguiente?.second?.first ?: t.length), siguiente?.first?.esFecha == true) ?: return@forEachIndexed
        val destino = bloques.lastOrNull()?.first ?: cabecera
        if (etiqueta !in destino) destino[etiqueta] = valor
    }

    val repetidas = HashMap<String, Int>()
    val movimientos = bloques.mapNotNull { (b, numerada) ->
        val acto = b[Etiqueta.ACTO]
        val sumilla = b[Etiqueta.SUMILLA]
        val resolucion = b[Etiqueta.RESOLUCION]
        // El detalle de cada cédula repite «Fecha de Resolución», pero sin número, acto ni sumilla: no es otra actuación
        if (acto == null && sumilla == null && !(numerada && resolucion != null)) return@mapNotNull null
        val fecha = fechaPeruana(b[Etiqueta.FECHA_RESOLUCION] ?: b[Etiqueta.FECHA_INGRESO]) ?: return@mapNotNull null
        val tipo = if (Etiqueta.FECHA_RESOLUCION in b) TipoMovimientoCej.RESOLUCION else TipoMovimientoCej.INGRESO
        // El CEJ completa la resolución de un escrito cuando lo proveen: no lo convierte en otro
        val resolucionPropia = if (tipo == TipoMovimientoCej.RESOLUCION) normal(resolucion) else ""
        val base = listOf(tipo.valor, fecha.toString(), normal(acto), resolucionPropia, normal(sumilla)).joinToString("|")
        val n = (repetidas[base] ?: 0) + 1
        repetidas[base] = n
        MovimientoLeido(resumir(if (n > 1) "$base#$n" else base), tipo, fecha, acto, resolucion, sumilla)
    }.sortedByDescending { it.fecha }

    return FichaCej(
        numero = extraerNumeroExpediente(cabecera[Etiqueta.EXPEDIENTE] ?: t)?.numero?.valor,
        organo = cabecera[Etiqueta.ORGANO],
        especialista = cabecera[Etiqueta.ESPECIALISTA],
        estadoProceso = cabecera[Etiqueta.ESTADO],
        movimientos = movimientos,
        masPaginas = RE_MAS_PAGINAS.containsMatchIn(t),
    )
}

/** Título breve de una actuación, p. ej. «AUTO · Res. SIETE». */
fun tituloMovimiento(tipo: TipoMovimientoCej, acto: String?, resolucion: String?): String {
    val base = acto ?: if (tipo == TipoMovimientoCej.INGRESO) "Escrito ingresado" else "Resolución"
    return if (resolucion != null) "$base · Res. $resolucion" else base
}
