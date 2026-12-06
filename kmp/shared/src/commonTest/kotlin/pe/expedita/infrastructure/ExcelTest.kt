package pe.expedita.infrastructure

import pe.expedita.application.ErrorDeNegocio
import pe.expedita.infrastructure.excel.LectorExcelXlsx
import pe.expedita.infrastructure.zip.Zip
import pe.expedita.testing.prueba
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Libro .xlsx real (entradas con DEFLATE) generado con .NET: hojas «Hoja 1», «Hoja 8 » (prohibida) y «Otra & más». */
private const val XLSX_B64 =
        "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"

@OptIn(ExperimentalEncodingApi::class)
private val XLSX: ByteArray = Base64.decode(XLSX_B64)

class ExcelTest {
    @Test
    fun descomprimeEntradasDeflate() {
        val partes = Zip.leer(XLSX) { it == "xl/workbook.xml" }
        val xml = partes.getValue("xl/workbook.xml").decodeToString()
        assertTrue(xml.startsWith("<?xml"))
        assertTrue("Otra &amp; más" in xml)
    }

    @Test
    fun hojasOmiteLaProhibida() = prueba {
        assertEquals(listOf("Hoja 1", "Otra & más"), LectorExcelXlsx.hojas(XLSX))
    }

    @Test
    fun leeLaHojaConTitulosArribaYCeldasVacias() = prueba {
        val filas = LectorExcelXlsx.leerHoja(XLSX, "Hoja 1")
        assertEquals(2, filas.size)
        assertEquals("01234-2025-0-1801-JR-LA-05", filas[0]["Nº de expedientes"])
        assertEquals("María Pérez & Cía", filas[0]["Cliente"])
        assertEquals(1500.5, filas[0]["Monto de petitorio"])
        assertEquals("00456-2024", filas[1]["Nº de expedientes"])
        assertEquals(null, filas[1]["Cliente"])
        assertEquals(20.0, filas[1]["Monto de petitorio"])
    }

    @Test
    fun resuelveRutasAbsolutasYNombresConEntidades() = prueba {
        assertEquals(2, LectorExcelXlsx.leerHoja(XLSX, "Otra & más").size)
    }

    @Test
    fun noLeeLaHoja8NiUnaInexistente() = prueba {
        assertFailsWith<ErrorDeNegocio> { LectorExcelXlsx.leerHoja(XLSX, "Hoja 8 ") }
        assertFailsWith<ErrorDeNegocio> { LectorExcelXlsx.leerHoja(XLSX, "No existe") }
        assertFailsWith<ErrorDeNegocio> { LectorExcelXlsx.leerHoja(byteArrayOf(1, 2, 3), "Hoja 1") }
    }
}
