package pe.expedita.domain.whatsapp

import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatTest {
    @Test
    fun leeElFormatoDeAndroidConMensajesDeVariasLineas() {
        val m = leerChat(
            listOf(
                "05/11/2026, 09:12 - Los mensajes y las llamadas están cifrados de extremo a extremo.",
                "05/11/2026, 14:33 - María Pérez: Exp LA-04 presenté pedido de sentencia",
                "cargo 4521-2026",
                "05/11/2026, 14:40 - Juan: <Multimedia omitido>",
                "06/11/2026, 08:05 - Juan: Visité el 5° juzgado, falta proveer",
            ).joinToString("\n"),
        )
        assertEquals(2, m.size)
        assertEquals("María Pérez", m[0].autor)
        assertEquals(d("2026-11-05"), m[0].fecha)
        assertEquals("14:33", m[0].hora)
        assertEquals("Exp LA-04 presenté pedido de sentencia\ncargo 4521-2026", m[0].texto)
        assertEquals("Juan", m[1].autor)
        assertEquals(d("2026-11-06"), m[1].fecha)
        assertEquals("2026-11-05T14:33-0", m[0].id)
    }

    @Test
    fun leeElFormatoDeIphoneConAnioDeDosDigitosYSegundos() {
        val m = leerChat("[5/11/26, 14:33:05] Rosa Quispe: Revisé CEJ del LA-02, sin novedades")
        assertEquals("Rosa Quispe", m[0].autor)
        assertEquals(d("2026-11-05"), m[0].fecha)
        assertEquals("14:33", m[0].hora)
        assertEquals("Revisé CEJ del LA-02, sin novedades", m[0].texto)
    }

    @Test
    fun filtraPorFechaYAutor() {
        val m = leerChat(listOf("01/11/2026, 10:00 - Ana: viejo", "05/11/2026, 10:00 - Ana: nuevo", "05/11/2026, 11:00 - Otro: ajeno").joinToString("\n"))
        assertEquals(listOf("nuevo"), filtrarMensajes(m, d("2026-11-03"), listOf("ana")).map { it.texto })
    }

    @Test
    fun ignoraMarcasDeDireccionYEspaciosEspeciales() {
        // U+200E al inicio y U+202F entre la hora y «PM» (exportaciones recientes de iPhone)
        val m = leerChat("‎[5/11/26, 2:33 PM] Rosa: hola")
        assertEquals("02:33", m[0].hora)
        assertEquals("hola", m[0].texto)
    }
}
