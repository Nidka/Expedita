package pe.expedita.domain.expediente

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertNotNull

class FormatoNumeroTest {
    @Test
    fun insertaGuionesYMayusculas() {
        assertEquals("00456-2024-0-1801-JP-LA-02", formatearNumeroExpediente("00456202401801jpla02"))
        assertEquals("00456-2024-0", formatearNumeroExpediente("0045620240"))
    }

    @Test
    fun noPoneGuionFinalHastaQueLlegaOtroCaracter() {
        assertEquals("00456", formatearNumeroExpediente("00456"))
        assertEquals("00456-2", formatearNumeroExpediente("004562"))
    }

    @Test
    fun esIdempotenteYRespetaGuionesEscritos() {
        val ok = "00456-2024-0-1801-JP-LA-02"
        assertEquals(ok, formatearNumeroExpediente(ok))
        assertEquals("456-2024-0", formatearNumeroExpediente("456-2024-0"))
    }

    @Test
    fun descartaCaracteresInvalidosYElExceso() {
        assertEquals("00456-2024", formatearNumeroExpediente("0045a62024"))
        assertEquals("00456-2024-0-1801-JP-LA-02", formatearNumeroExpediente("00456-2024-0-1801-JP-LA-029999"))
    }

    @Test
    fun cursorSigueElCaracterEscrito() {
        // Se escribe un dígito en medio del texto: el cursor queda justo después de él.
        val r = formatearNumeroExpedienteConCursor("004562", 6)
        assertEquals(TextoConCursor("00456-2", 7), r)
        val medio = formatearNumeroExpedienteConCursor("00456-2024", 3)
        assertEquals(3, medio.cursor)
        assertEquals(0, formatearNumeroExpedienteConCursor("0045", 0).cursor)
    }

    @Test
    fun validaSoloNumerosCompletos() {
        assertNull(validarNumeroExpediente(""))
        assertNull(validarNumeroExpediente("00456-2024-0-1801-JP-LA-02"))
        assertNotNull(validarNumeroExpediente("00456-2024"))
    }
}
