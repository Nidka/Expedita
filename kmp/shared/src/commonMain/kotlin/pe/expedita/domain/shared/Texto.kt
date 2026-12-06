package pe.expedita.domain.shared

/**
 * Ayudantes de texto que en el TS vienen del motor de JavaScript (normalize, localeCompare, \s)
 * y que en Kotlin común hay que dar explícitamente para que el resultado sea igual en JVM, Wasm e iOS.
 */

/** Equivalente de `\s` de JavaScript (incluye NBSP, espacios Unicode y BOM) para usar dentro de una clase `[...]`. */
const val ESPACIO: String = "\\s\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"

private val GRUPOS_TILDES: List<Pair<Char, String>> = listOf(
    'A' to "ÀÁÂÃÄÅĀĂĄ", 'a' to "àáâãäåāăą",
    'C' to "ÇĆĈĊČ", 'c' to "çćĉċč",
    'D' to "Ď", 'd' to "ď",
    'E' to "ÈÉÊËĒĔĖĘĚ", 'e' to "èéêëēĕėęě",
    'G' to "ĜĞĠĢ", 'g' to "ĝğġģ",
    'H' to "Ĥ", 'h' to "ĥ",
    'I' to "ÌÍÎÏĨĪĬĮİ", 'i' to "ìíîïĩīĭį",
    'J' to "Ĵ", 'j' to "ĵ",
    'K' to "Ķ", 'k' to "ķ",
    'L' to "ĹĻĽ", 'l' to "ĺļľ",
    'N' to "ÑŃŅŇ", 'n' to "ñńņň",
    'O' to "ÒÓÔÕÖŌŎŐ", 'o' to "òóôõöōŏő",
    'R' to "ŔŖŘ", 'r' to "ŕŗř",
    'S' to "ŚŜŞŠ", 's' to "śŝşš",
    'T' to "ŢŤ", 't' to "ţť",
    'U' to "ÙÚÛÜŨŪŬŮŰŲ", 'u' to "ùúûüũūŭůűų",
    'W' to "Ŵ", 'w' to "ŵ",
    'Y' to "ÝŶŸ", 'y' to "ýÿŷ",
    'Z' to "ŹŻŽ", 'z' to "źżž",
)

private val MAPA_TILDES: Map<Char, Char> = buildMap {
    for ((base, chars) in GRUPOS_TILDES) for (c in chars) put(c, base)
}

/**
 * Equivalente de `s.normalize('NFD').replace(/[̀-ͯ]/g, '')`: quita tildes, diéresis y la tilde de la ñ.
 * Cubre Latin-1 y Latin Extendido-A (suficiente para nombres y textos en español).
 */
fun quitarTildes(s: String): String {
    val sb = StringBuilder(s.length)
    for (ch in s) {
        if (ch in '̀'..'ͯ') continue
        sb.append(MAPA_TILDES[ch] ?: ch)
    }
    return sb.toString()
}

/** `.slice(desde, hasta)` de JS: no falla si los índices exceden el largo. */
fun String.cortar(desde: Int, hasta: Int = length): String {
    val d = desde.coerceIn(0, length)
    val h = hasta.coerceIn(d, length)
    return substring(d, h)
}

/** `a || b` de JS para textos: usa [otro] si el actual es nulo o vacío. */
fun String?.oSiVacio(otro: String?): String? = if (this.isNullOrEmpty()) otro else this

/** `Math.round` de JS (mitades hacia +∞), distinto del redondeo bancario de Kotlin. */
fun redondear(x: Double): Int = kotlin.math.floor(x + 0.5).toInt()

private fun rangoPrimario(c: Char): Int = when {
    c.isWhitespace() -> c.code
    c in '0'..'9' -> 20_000 + c.code
    c.isLetter() -> 30_000 + c.code
    else -> 10_000 + c.code
}

private fun baseDe(c: Char): Char = if (c == 'ñ') 'ñ' else (MAPA_TILDES[c] ?: c)

private fun rangoLetra(base: Char): Int =
    if (base == 'ñ') rangoPrimario('n') * 2 + 1 else rangoPrimario(base) * 2

private fun compararPrimario(a: String, b: String, numerico: Boolean): Int {
    var i = 0
    var j = 0
    while (i < a.length && j < b.length) {
        val ca = a[i]
        val cb = b[j]
        if (numerico && ca in '0'..'9' && cb in '0'..'9') {
            var ie = i
            while (ie < a.length && a[ie] in '0'..'9') ie++
            var je = j
            while (je < b.length && b[je] in '0'..'9') je++
            val na = a.substring(i, ie).trimStart('0')
            val nb = b.substring(j, je).trimStart('0')
            if (na.length != nb.length) return na.length.compareTo(nb.length)
            val c = na.compareTo(nb)
            if (c != 0) return c
            i = ie
            j = je
            continue
        }
        val ba = baseDe(ca)
        val bb = baseDe(cb)
        if (ba != bb) return rangoLetra(ba).compareTo(rangoLetra(bb))
        i++
        j++
    }
    return (a.length - i).compareTo(b.length - j)
}

private fun compararSecundario(a: String, b: String): Int {
    val n = minOf(a.length, b.length)
    for (i in 0 until n) {
        if (a[i] != b[i]) {
            val ta = MAPA_TILDES.containsKey(a[i])
            val tb = MAPA_TILDES.containsKey(b[i])
            if (ta != tb) return if (ta) 1 else -1
        }
    }
    return 0
}

/**
 * Aproximación de `a.localeCompare(b, 'es', { numeric })` (ICU): primero letras sin tildes ni mayúsculas
 * (con la ñ entre n y o), luego tildes, luego minúscula antes que mayúscula.
 */
fun compararEs(a: String, b: String, numerico: Boolean = false): Int {
    val ka = a.lowercase()
    val kb = b.lowercase()
    val c1 = compararPrimario(ka, kb, numerico)
    if (c1 != 0) return c1
    val c2 = compararSecundario(ka, kb)
    if (c2 != 0) return c2
    val n = minOf(a.length, b.length)
    for (i in 0 until n) {
        if (a[i] != b[i]) {
            val ua = a[i].isUpperCase()
            val ub = b[i].isUpperCase()
            if (ua != ub) return if (ua) 1 else -1
        }
    }
    return a.length.compareTo(b.length)
}

/** `String(v)` de JS para los valores de una celda o fila: los números enteros no llevan «.0». */
fun textoJs(v: Any): String = when (v) {
    is Double -> if (v.isFinite() && v == kotlin.math.floor(v) && kotlin.math.abs(v) < 1e15) v.toLong().toString() else v.toString()
    is Float -> textoJs(v.toDouble())
    else -> v.toString()
}
