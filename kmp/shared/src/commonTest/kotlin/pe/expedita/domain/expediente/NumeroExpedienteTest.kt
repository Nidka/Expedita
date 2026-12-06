package pe.expedita.domain.expediente

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumeroExpedienteTest {
    @Test
    fun normalizaCerosYMayusculas() {
        val n = parsearNumeroExpediente("5328-2022-0-1801-jp-la-4")
        assertEquals("05328-2022-0-1801-JP-LA-04", n?.valor)
        assertEquals("LA", n?.especialidad)
        assertEquals("JP", n?.instancia)
    }

    @Test
    fun aceptaIncidentesDeVariosDigitosYEspaciosAlrededorDeGuiones() {
        assertEquals("11417-2026-90-1801-JR-DC-06", parsearNumeroExpediente("11417 - 2026 - 90 - 1801 - JR - DC - 06")?.valor)
    }

    @Test
    fun rechazaNumerosIncompletos() {
        assertNull(parsearNumeroExpediente("05328-2022-1801-JP-LA-04"))
    }

    @Test
    fun separaElTextoSobranteDeUnaCeldaDelCuadro() {
        val r = extraerNumeroExpediente("01727-2018-0-1601-JR-LA-06 (cc 406007)")
        assertEquals("01727-2018-0-1601-JR-LA-06", r?.numero?.valor)
        assertEquals("(cc 406007)", r?.resto)
        assertEquals("Cod. Cautelar 043502", extraerNumeroExpediente("05139-2025-0-1864-JR-LA-09 / Cod. Cautelar 043502")?.resto)
    }

    @Test
    fun encuentraElNumeroDentroDeUnCorreoDelSinoe() {
        val correo = "Se le notifica en el EXPEDIENTE N° 00422-2026-0-1602-JR-LA-02 la RESOLUCIÓN 3"
        assertEquals(listOf("00422-2026-0-1602-JR-LA-02"), extraerTodos(correo).map { it.valor })
    }
}
