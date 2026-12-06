package pe.expedita.domain.expediente

import pe.expedita.domain.shared.ESPACIO

/**
 * Código de expediente del Poder Judicial del Perú:
 * NNNNN-AAAA-I-DDDD-XX-YY-JJ
 * número · año · incidente/cuaderno · distrito judicial · instancia · especialidad · juzgado
 */
data class NumeroExpediente(
    /** Forma normalizada, p. ej. `05328-2022-0-1801-JP-LA-04` */
    val valor: String,
    val numero: String,
    val anio: String,
    val incidente: String,
    val distrito: String,
    val instancia: String,
    val especialidad: String,
    val juzgado: String,
)

data class ResultadoExtraccion(
    val numero: NumeroExpediente,
    /** Texto que acompañaba al número en el cuadro, p. ej. «(cc 406007)». Va a notas. */
    val resto: String,
)

private const val ESP = "[$ESPACIO]*"

/** Se usa `[0-9]` y `[A-Za-z]` (no `\d`) para que el resultado no dependa del motor de regex. */
private val PATRON_NUMERO =
    "([0-9]{1,5})${ESP}-${ESP}([0-9]{4})${ESP}-${ESP}([0-9]{1,3})${ESP}-${ESP}([0-9]{4})${ESP}-${ESP}" +
        "([A-Za-z]{2})${ESP}-${ESP}([A-Za-z]{2})${ESP}-${ESP}([0-9]{1,2})"

private val RE_NUMERO = Regex(PATRON_NUMERO)

val INSTANCIAS: Map<String, String> = mapOf(
    "JR" to "Juzgado especializado",
    "JP" to "Juzgado de paz letrado",
    "JM" to "Juzgado mixto",
    "SP" to "Sala superior",
    "SC" to "Sala civil",
    "SU" to "Corte Suprema",
)

val ESPECIALIDADES: Map<String, String> = mapOf(
    "CI" to "Civil",
    "CO" to "Comercial",
    "LA" to "Laboral",
    "FC" to "Familia civil",
    "FT" to "Familia tutelar",
    "FP" to "Familia penal",
    "PE" to "Penal",
    "CA" to "Contencioso administrativo",
    "DC" to "Constitucional",
)

private fun construir(m: MatchResult): NumeroExpediente {
    val g = m.groupValues
    val numero = g[1].padStart(5, '0')
    val anio = g[2]
    val incidente = g[3].toInt().toString()
    val distrito = g[4]
    val instancia = g[5].uppercase()
    val especialidad = g[6].uppercase()
    val juzgado = g[7].padStart(2, '0')
    return NumeroExpediente(
        valor = "$numero-$anio-$incidente-$distrito-$instancia-$especialidad-$juzgado",
        numero = numero,
        anio = anio,
        incidente = incidente,
        distrito = distrito,
        instancia = instancia,
        especialidad = especialidad,
        juzgado = juzgado,
    )
}

private val RE_BORDES = Regex("^[$ESPACIO/,;:-]+|[$ESPACIO/,;:-]+$")
private val RE_ESPACIOS_DOBLES = Regex("[$ESPACIO]{2,}")

/** Busca un número de expediente dentro de un texto libre (correo, celda de Excel, WhatsApp). */
fun extraerNumeroExpediente(texto: String): ResultadoExtraccion? {
    val m = RE_NUMERO.find(texto) ?: return null
    val resto = (texto.substring(0, m.range.first) + " " + texto.substring(m.range.last + 1))
        .replace(RE_BORDES, "")
        .replace(RE_ESPACIOS_DOBLES, " ")
        .trim()
    return ResultadoExtraccion(construir(m), resto)
}

/** Valida y normaliza un número escrito por el usuario. Devuelve null si no es válido. */
fun parsearNumeroExpediente(texto: String): NumeroExpediente? {
    val limpio = texto.trim()
    val m = RE_NUMERO.matchEntire(limpio) ?: return null
    return construir(m)
}

/** Todos los números de expediente que aparecen en un texto, sin repetir. */
fun extraerTodos(texto: String): List<NumeroExpediente> {
    val vistos = LinkedHashMap<String, NumeroExpediente>()
    for (m in RE_NUMERO.findAll(texto)) {
        val n = construir(m)
        vistos[n.valor] = n
    }
    return vistos.values.toList()
}
