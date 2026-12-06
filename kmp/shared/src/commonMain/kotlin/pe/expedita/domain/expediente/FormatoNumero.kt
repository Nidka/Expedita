package pe.expedita.domain.expediente

/** Texto formateado y la posición del cursor dentro de él. */
data class TextoConCursor(val texto: String, val cursor: Int)

/** Largo de cada tramo de NNNNN-AAAA-N-NNNN-XX-XX-NN y si es numérico (true) o de letras (false). */
private val TRAMOS = listOf(5 to true, 4 to true, 1 to true, 4 to true, 2 to false, 2 to false, 2 to true)

/**
 * Da formato de expediente peruano mientras se escribe: mayúsculas, solo dígitos o letras según el tramo
 * y guion automático al llenarse un tramo (el guion se escribe recién cuando llega el siguiente carácter).
 * También respeta el guion que la persona escribe a mano para cerrar un tramo corto (`456-2024`).
 * [cursor] es la posición en [texto]; el resultado trae la posición equivalente en el texto formateado.
 */
fun formatearNumeroExpedienteConCursor(texto: String, cursor: Int = texto.length): TextoConCursor {
    val sb = StringBuilder()
    var tramo = 0
    var cuenta = 0
    val limite = cursor.coerceIn(0, texto.length)
    var cursorSalida = 0
    for ((i, ch) in texto.withIndex()) {
        if (i == limite) cursorSalida = sb.length
        when {
            ch == '-' || ch == ' ' -> if (cuenta > 0 && tramo < TRAMOS.lastIndex) { sb.append('-'); tramo++; cuenta = 0 }
            ch.isLetterOrDigit() -> {
                var c = ch
                var (largo, numerico) = TRAMOS[tramo]
                // Tramo lleno: pasa al siguiente (con guion) si el carácter encaja; si no, se descarta.
                if (cuenta == largo) {
                    if (tramo == TRAMOS.lastIndex) continue
                    sb.append('-'); tramo++; cuenta = 0
                    largo = TRAMOS[tramo].first; numerico = TRAMOS[tramo].second
                }
                val ok = if (numerico) c in '0'..'9' else c in 'a'..'z' || c in 'A'..'Z'
                if (ok) { sb.append(c.uppercaseChar()); cuenta++ }
            }
        }
    }
    if (limite == texto.length) cursorSalida = sb.length
    return TextoConCursor(sb.toString(), cursorSalida)
}

fun formatearNumeroExpediente(texto: String): String = formatearNumeroExpedienteConCursor(texto).texto

/** Mensaje breve si el número está incompleto o mal formado; null si es válido o está vacío. */
fun validarNumeroExpediente(texto: String): String? = when {
    texto.isBlank() -> null
    parsearNumeroExpediente(texto) != null -> null
    else -> "Revisa el número: debe verse como 00456-2024-0-1801-JP-LA-02."
}
