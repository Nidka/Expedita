package pe.expedita.infrastructure.word

import pe.expedita.application.GeneradorWord
import pe.expedita.application.Membrete
import pe.expedita.infrastructure.zip.Zip
import kotlin.time.Clock

/**
 * Genera un .docx (Office Open XML) sin librerías: solo XML y un zip con entradas sin comprimir.
 * Formato habitual de escritos en el Perú: A4, Arial 12, interlineado 1.5, texto justificado,
 * margen izquierdo de 3 cm. El membrete va en el encabezado de cada página y la numeración en el pie.
 *
 * Convenciones del texto: «>> » alinea a la derecha, «^^ » centra, **negrita**.
 */

private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

private const val W =
    "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""

private val RE_NEGRITA = Regex("\\*\\*[^*]+\\*\\*")

/** Texto con **negrita** → runs de Word */
private fun runs(texto: String, rPr: String = ""): String {
    val partes = ArrayList<String>()
    var i = 0
    for (m in RE_NEGRITA.findAll(texto)) {
        if (m.range.first > i) partes.add(texto.substring(i, m.range.first))
        partes.add(m.value)
        i = m.range.last + 1
    }
    if (i < texto.length) partes.add(texto.substring(i))
    return partes.filter { it.isNotEmpty() }.joinToString("") { t ->
        val negrita = t.startsWith("**") && t.endsWith("**") && t.length > 4
        val contenido = if (negrita) t.substring(2, t.length - 2) else t
        val props = rPr + if (negrita) "<w:b/>" else ""
        "<w:r>${if (props.isNotEmpty()) "<w:rPr>$props</w:rPr>" else ""}<w:t xml:space=\"preserve\">${esc(contenido)}</w:t></w:r>"
    }
}

private fun parrafo(linea: String): String {
    var alin = "both"
    var t = linea
    if (t.startsWith(">> ")) {
        alin = "right"
        t = t.substring(3)
    } else if (t.startsWith("^^ ")) {
        alin = "center"
        t = t.substring(3)
    }
    // Las líneas de la cabecera (a la derecha) van juntas, sin espacio entre ellas
    val espacio = if (alin == "both") "<w:spacing w:after=\"120\"/>" else "<w:spacing w:after=\"0\"/>"
    return "<w:p><w:pPr><w:jc w:val=\"$alin\"/>$espacio</w:pPr>${if (t.isNotBlank()) runs(t) else ""}</w:p>"
}

fun documentoXml(texto: String): String {
    val cuerpo = texto.replace("\r\n", "\n").replace('\r', '\n').split('\n').joinToString("") { parrafo(it) }
    return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
        "<w:document $W><w:body>$cuerpo<w:sectPr><w:headerReference w:type=\"default\" r:id=\"rIdEncabezado\"/><w:footerReference w:type=\"default\" r:id=\"rIdPie\"/><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1418\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1701\" w:header=\"567\" w:footer=\"567\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>"
}

private fun encabezadoXml(m: Membrete): String {
    val titulo = m.titulo?.trim()?.takeIf { it.isNotEmpty() }
    val lineas = (m.detalle ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    if (titulo == null && lineas.isEmpty()) return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:hdr $W><w:p/></w:hdr>"
    val ultimo = if (lineas.isNotEmpty()) lineas.size - 1 else -1
    val borde = "<w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"6\" w:color=\"8C1D2B\"/></w:pBdr>"
    fun p(contenido: String, conBorde: Boolean) =
        "<w:p><w:pPr>${if (conBorde) borde else ""}<w:jc w:val=\"center\"/><w:spacing w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>$contenido</w:p>"
    val partes = ArrayList<String>()
    if (titulo != null) partes.add(p(runs(titulo, "<w:b/><w:color w:val=\"8C1D2B\"/><w:sz w:val=\"28\"/>"), ultimo < 0))
    lineas.forEachIndexed { i, l -> partes.add(p(runs(l, "<w:color w:val=\"595959\"/><w:sz w:val=\"17\"/>"), i == ultimo)) }
    partes.add("<w:p><w:pPr><w:spacing w:after=\"0\"/></w:pPr></w:p>")
    return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:hdr $W>${partes.joinToString("")}</w:hdr>"
}

private const val RUN_PIE = "<w:rPr><w:color w:val=\"808080\"/><w:sz w:val=\"18\"/></w:rPr>"
private val PIE =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:ftr $W><w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:after=\"0\"/></w:pPr>" +
        "<w:r>$RUN_PIE<w:fldChar w:fldCharType=\"begin\"/></w:r><w:r>$RUN_PIE<w:instrText xml:space=\"preserve\"> PAGE </w:instrText></w:r>" +
        "<w:r>$RUN_PIE<w:fldChar w:fldCharType=\"separate\"/></w:r><w:r>$RUN_PIE<w:t>1</w:t></w:r><w:r>$RUN_PIE<w:fldChar w:fldCharType=\"end\"/></w:r></w:p></w:ftr>"

private const val ESTILOS =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:eastAsia=\"Arial\" w:cs=\"Arial\"/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/><w:lang w:val=\"es-PE\"/></w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after=\"120\" w:line=\"360\" w:lineRule=\"auto\"/></w:pPr></w:pPrDefault></w:docDefaults><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/><w:qFormat/></w:style></w:styles>"

private const val TIPOS =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/><Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/><Override PartName=\"/word/header1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml\"/><Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/><Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/></Types>"

private const val RELS =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/></Relationships>"

private const val RELS_DOC =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rIdEstilos\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/><Relationship Id=\"rIdEncabezado\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/header\" Target=\"header1.xml\"/><Relationship Id=\"rIdPie\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer1.xml\"/></Relationships>"

private fun core(titulo: String, autor: String) =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"><dc:title>${esc(titulo)}</dc:title><dc:creator>${esc(autor)}</dc:creator><dcterms:created xsi:type=\"dcterms:W3CDTF\">${Clock.System.now().toString().take(19)}Z</dcterms:created></cp:coreProperties>"

fun generarDocx(texto: String, membrete: Membrete, titulo: String = "Escrito"): ByteArray = Zip.escribir(
    listOf(
        "[Content_Types].xml" to TIPOS.encodeToByteArray(),
        "_rels/.rels" to RELS.encodeToByteArray(),
        "docProps/core.xml" to core(titulo, membrete.titulo?.takeIf { it.isNotEmpty() } ?: "Expedita").encodeToByteArray(),
        "word/document.xml" to documentoXml(texto).encodeToByteArray(),
        "word/styles.xml" to ESTILOS.encodeToByteArray(),
        "word/header1.xml" to encabezadoXml(membrete).encodeToByteArray(),
        "word/footer1.xml" to PIE.encodeToByteArray(),
        "word/_rels/document.xml.rels" to RELS_DOC.encodeToByteArray(),
    ),
)

object GeneradorWordDocx : GeneradorWord {
    override fun generar(texto: String, membrete: Membrete, titulo: String?): ByteArray = generarDocx(texto, membrete, titulo ?: "Escrito")
}
