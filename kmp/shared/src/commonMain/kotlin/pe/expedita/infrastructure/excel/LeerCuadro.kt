package pe.expedita.infrastructure.excel

import pe.expedita.application.ErrorDeNegocio
import pe.expedita.application.LectorExcel
import pe.expedita.domain.expediente.hojaPermitida
import pe.expedita.domain.expediente.normalizarEncabezado
import pe.expedita.domain.shared.textoJs
import pe.expedita.infrastructure.zip.Zip

/**
 * Lector de .xlsx sin librerías (zip + XML). Devuelve las celdas como texto, Double o Boolean;
 * las fechas llegan como número de serie de Excel (el dominio ya las entiende).
 */
object LectorExcelXlsx : LectorExcel {
    private val RE_HOJA = Regex("<sheet\\b[^>]*>")
    private val RE_ATRIBUTO = Regex("([A-Za-z:]+)=\"([^\"]*)\"")
    private val RE_FILA = Regex("<row\\b[^>]*?(?:/>|>(.*?)</row>)", RegexOption.DOT_MATCHES_ALL)
    private val RE_CELDA = Regex("<c\\b([^>]*?)(?:/>|>(.*?)</c>)", RegexOption.DOT_MATCHES_ALL)
    private val RE_SI = Regex("<si\\b[^>]*?(?:/>|>(.*?)</si>)", RegexOption.DOT_MATCHES_ALL)
    private val RE_T = Regex("<t\\b[^>]*?(?:/>|>(.*?)</t>)", RegexOption.DOT_MATCHES_ALL)
    private val RE_V = Regex("<v>(.*?)</v>", RegexOption.DOT_MATCHES_ALL)
    private val RE_ENTIDAD = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|amp|lt|gt|quot|apos);")

    private fun atributos(s: String): Map<String, String> =
        RE_ATRIBUTO.findAll(s).associate { it.groupValues[1] to desescapar(it.groupValues[2]) }

    private fun desescapar(s: String): String =
        if ('&' !in s) s else RE_ENTIDAD.replace(s) { m ->
            when (val e = m.groupValues[1]) {
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos" -> "'"
                else -> {
                    val cp = if (e.startsWith("#x")) e.substring(2).toInt(16) else e.substring(1).toInt()
                    codePointATexto(cp)
                }
            }
        }

    private fun codePointATexto(cp: Int): String =
        if (cp < 0x10000) cp.toChar().toString()
        else {
            val c = cp - 0x10000
            charArrayOf((0xD800 + (c shr 10)).toChar(), (0xDC00 + (c and 0x3FF)).toChar()).concatToString()
        }

    private class Hoja(val nombre: String, val rid: String?)

    private fun hojasDe(xml: String): List<Hoja> = RE_HOJA.findAll(xml).map {
        val a = atributos(it.value)
        Hoja(a["name"] ?: "", a["r:id"])
    }.toList()

    private fun abrir(archivo: ByteArray, filtro: (String) -> Boolean): Map<String, ByteArray> =
        try {
            Zip.leer(archivo, filtro)
        } catch (e: Exception) {
            throw ErrorDeNegocio("No se pudo leer el archivo. ¿Es un .xlsx válido?")
        }

    override suspend fun hojas(archivo: ByteArray): List<String> {
        val partes = abrir(archivo) { it == "xl/workbook.xml" }
        val indice = partes["xl/workbook.xml"] ?: throw ErrorDeNegocio("El archivo no parece un libro de Excel (.xlsx).")
        return hojasDe(indice.decodeToString()).map { it.nombre }.filter { hojaPermitida(it) }
    }

    override suspend fun leerHoja(archivo: ByteArray, hoja: String): List<Map<String, Any?>> {
        if (!hojaPermitida(hoja)) throw ErrorDeNegocio("Esa hoja no se puede importar.")
        // Primero solo el índice y las relaciones; después únicamente la hoja pedida y las cadenas compartidas.
        val base = abrir(archivo) { it == "xl/workbook.xml" || it == "xl/_rels/workbook.xml.rels" }
        val libro = base["xl/workbook.xml"] ?: throw ErrorDeNegocio("El archivo no parece un libro de Excel (.xlsx).")
        val destino = hojasDe(libro.decodeToString()).firstOrNull { it.nombre == hoja }
            ?: throw ErrorDeNegocio("El archivo no tiene la hoja «$hoja».")
        val rels = base["xl/_rels/workbook.xml.rels"]?.decodeToString() ?: ""
        val ruta = Regex("<Relationship\\b[^>]*>").findAll(rels).map { atributos(it.value) }
            .firstOrNull { it["Id"] == destino.rid }?.get("Target")
            ?.let { if (it.startsWith("/")) it.removePrefix("/") else "xl/$it" }
            ?: throw ErrorDeNegocio("No se pudo leer la hoja «$hoja».")
        val partes = abrir(archivo) { it == ruta || it == "xl/sharedStrings.xml" }
        val xmlHoja = partes[ruta]?.decodeToString() ?: throw ErrorDeNegocio("No se pudo leer la hoja «$hoja».")
        val compartidas = partes["xl/sharedStrings.xml"]?.decodeToString()?.let(::cadenasCompartidas) ?: emptyList()
        return aFilasCuadro(filasDe(xmlHoja, compartidas), hoja)
    }

    private fun cadenasCompartidas(xml: String): List<String> = RE_SI.findAll(xml).map { si ->
        RE_T.findAll(si.groupValues[1]).joinToString("") { desescapar(it.groupValues[1]) }
    }.toList()

    private fun columna(ref: String): Int {
        var n = 0
        for (c in ref) {
            if (c !in 'A'..'Z') break
            n = n * 26 + (c - 'A' + 1)
        }
        return n - 1
    }

    private fun filasDe(xml: String, compartidas: List<String>): List<List<Any?>> {
        val filas = ArrayList<List<Any?>>()
        for (f in RE_FILA.findAll(xml)) {
            val celdas = ArrayList<Any?>()
            for (c in RE_CELDA.findAll(f.groupValues[1])) {
                val a = atributos(c.groupValues[1])
                val cuerpo = c.groupValues[2]
                val col = a["r"]?.let(::columna)?.takeIf { it >= 0 } ?: celdas.size
                while (celdas.size < col) celdas.add(null)
                val v = RE_V.find(cuerpo)?.groupValues?.get(1)?.let(::desescapar)
                val valor: Any? = when (a["t"]) {
                    "s" -> v?.toIntOrNull()?.let { compartidas.getOrNull(it) }
                    "inlineStr" -> RE_T.findAll(cuerpo).joinToString("") { desescapar(it.groupValues[1]) }
                    "str" -> v
                    "b" -> v == "1"
                    "e" -> null
                    else -> v?.toDoubleOrNull() ?: v
                }
                celdas.add(valor)
            }
            filas.add(celdas)
        }
        return filas
    }

    /** Detecta la fila de encabezados aunque el cuadro tenga títulos arriba. */
    internal fun aFilasCuadro(filas: List<List<Any?>>, hoja: String): List<Map<String, Any?>> {
        val iEnc = filas.indexOfFirst { f ->
            f.any { it is String && Regex("^n[o]? de expediente").containsMatchIn(normalizarEncabezado(it)) }
        }
        if (iEnc < 0) throw ErrorDeNegocio("No se encontró la columna «Nº de expedientes» en la hoja «$hoja».")
        val enc = filas[iEnc].map { if (it == null) "" else textoJs(it) }
        return filas.drop(iEnc + 1)
            .filter { f -> f.any { it != null && textoJs(it).trim().isNotEmpty() } }
            .map { f ->
                val m = LinkedHashMap<String, Any?>()
                enc.forEachIndexed { i, h -> if (h.isNotEmpty()) m[h] = f.getOrNull(i) }
                m
            }
    }
}
