package pe.expedita.infrastructure

import pe.expedita.application.Membrete
import pe.expedita.infrastructure.word.documentoXml
import pe.expedita.infrastructure.word.generarDocx
import pe.expedita.infrastructure.zip.Zip
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class DocxTest {
    @Test
    fun armaElPaqueteConMembretePieYCuerpo() {
        val bytes = generarDocx(
            ">> Expediente: 1\n\n**SEÑOR JUEZ:**\nTexto con <signos> & más",
            Membrete(titulo = "Estudio Ríos", detalle = "Av. Lima 123\nTel. 999"),
        )
        val zip = Zip.leer(bytes)
        assertEquals(
            listOf(
                "[Content_Types].xml", "_rels/.rels", "docProps/core.xml", "word/_rels/document.xml.rels",
                "word/document.xml", "word/footer1.xml", "word/header1.xml", "word/styles.xml",
            ).sorted(),
            zip.keys.sorted(),
        )
        val doc = zip.getValue("word/document.xml").decodeToString()
        assertContains(doc, "<w:jc w:val=\"right\"/>")
        assertContains(doc, "<w:b/></w:rPr><w:t xml:space=\"preserve\">SEÑOR JUEZ:</w:t>")
        assertContains(doc, "Texto con &lt;signos&gt; &amp; más")
        val enc = zip.getValue("word/header1.xml").decodeToString()
        assertContains(enc, "Estudio Ríos")
        assertContains(enc, "Tel. 999")
    }

    @Test
    fun centraConCircunflejosYDejaParrafosVaciosParaLasLineasEnBlanco() {
        val doc = documentoXml("^^ Firma\n\nfin")
        assertContains(doc, "<w:jc w:val=\"center\"/>")
        assertEquals(3, Regex("<w:p>").findAll(doc).count())
    }

    @Test
    fun elZipTieneCrcValidoYSeLeeDeVuelta() {
        // CRC-32 de «123456789» = 0xCBF43926
        assertEquals(0xCBF43926.toInt(), Zip.crc32("123456789".encodeToByteArray()))
        val z = Zip.escribir(listOf("a.txt" to "hola".encodeToByteArray(), "d/b.txt" to ByteArray(0)))
        val leido = Zip.leer(z)
        assertEquals("hola", leido.getValue("a.txt").decodeToString())
        assertEquals(0, leido.getValue("d/b.txt").size)
    }
}
