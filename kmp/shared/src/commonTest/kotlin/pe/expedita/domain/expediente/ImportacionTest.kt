package pe.expedita.domain.expediente

import pe.expedita.domain.EstadoExpediente
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun fila(numero: String? = null, codigo: String? = null, cliente: String? = null, estado: String? = null, acto: String? = null): FilaCuadro =
    mapOf(
        "Nº de expedientes" to numero,
        "CODIGO" to codigo,
        "Cliente" to cliente,
        "Estado del proceso" to estado,
        "Último acto procesal" to acto,
    )

class ImportacionTest {
    @Test
    fun normalizaElCodigoInterno() {
        assertEquals("LA-01", normalizarCodigo("la - 01 "))
        assertEquals("LA-135", normalizarCodigo("LA-135"))
        assertNull(normalizarCodigo("  "))
    }

    @Test
    fun combinaConElCuadroActualizadoSinMezclarEtapaYEstado() {
        val r = importarCuadro(
            listOf(fila(numero = "06762-2023-0-1801-JP-LA-01", codigo = "LA - 01", estado = "Archivado")),
            listOf(
                fila(numero = "06762-2023-0-1801-JP-LA-01", estado = "En ejecución"),
                fila(numero = "00422-2026-0-1602-JR-LA-02", estado = "En calificación"),
            ),
        )
        assertEquals(1, r.expedientes.size)
        assertEquals("LA-01", r.expedientes[0].codigo)
        assertEquals(EstadoExpediente.ACTIVO, r.expedientes[0].estado)
        assertEquals("Ejecución", r.expedientes[0].etapa)
        assertEquals(listOf("00422-2026-0-1602-JR-LA-02"), r.soloEnActualizado.map { it.numero })
    }

    @Test
    fun fusionaNumerosRepetidosUniendoSusCodigos() {
        val r = importarCuadro(
            listOf(
                fila(numero = "01727-2018-0-1601-JR-LA-06", codigo = "LA-135"),
                fila(numero = "01727-2018-0-1601-JR-LA-06", codigo = "LA - 137"),
            ),
        )
        assertEquals(1, r.expedientes.size)
        assertEquals("LA-135 / LA-137", r.expedientes[0].codigo)
        assertEquals(1, r.fusionados.size)
    }

    @Test
    fun descartaFilasSinNumeroReconocible() {
        val r = importarCuadro(listOf(fila(numero = "sin número"), fila()))
        assertEquals(0, r.expedientes.size)
        assertEquals(listOf(2), r.descartadas.map { it.fila })
    }

    @Test
    fun numerosYFechasDeExcel() {
        val f = mapOf<String, Any?>(
            "Nº de expedientes" to "00123-2026-0-1801-JR-LA-01",
            "Monto de petitorio" to "S/ 1,234.50",
            "Monto sentenciado" to 500.0,
            "Fecha del último acto procesal" to 46000.0,
            "Falta realizar" to "Sí",
        )
        val e = importarCuadro(listOf(f)).expedientes.single()
        assertEquals(1234.5, e.montoPetitorio)
        assertEquals(500.0, e.montoSentenciado)
        assertEquals("2025-12-09", e.fechaUltimoActo.toString())
        assertEquals(true, e.faltaRealizar)
        assertEquals("2026-11-05", fecha("05/11/26").toString())
        assertEquals(false, hojaPermitida("Hoja 8"))
        assertEquals(true, hojaPermitida("Hoja 1"))
    }
}
