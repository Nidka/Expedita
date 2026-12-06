package pe.expedita.domain.avance

import kotlinx.serialization.json.Json
import pe.expedita.domain.Accion
import pe.expedita.domain.Audiencia
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.ModalidadAudiencia
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.TipoAudiencia
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.shared.sumarDias
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private val exp = Expediente(
    id = "e1", numero = "00123-2026-0-1801-JR-LA-01", via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO,
    demandante = "Ana Ríos", etapa = "Contestación",
)

private fun acc(fecha: String, expedienteId: String = "e1") = Accion(
    id = fecha, expedienteId = expedienteId, fecha = d(fecha), tipo = TipoAccion.ESCRITO_DE_IMPULSO,
    descripcion = "Nota interna", responsable = "Beto", creadoEn = fecha,
)

class AvanceTest {
    @Test
    fun muestraSoloTipoYFechaDelMasRecienteAlMasAntiguoSinDetalleInterno() {
        val r = construirAvance("Estudio", exp, listOf(acc("2026-10-01"), acc("2026-11-02"), acc("2026-11-01", "otro")), emptyList(), d("2026-11-05"))
        assertEquals("Ana Ríos", r.cliente)
        assertEquals(
            listOf(MovimientoCliente(d("2026-11-02"), "Escrito de impulso"), MovimientoCliente(d("2026-10-01"), "Escrito de impulso")),
            r.movimientos,
        )
        val json = Json.encodeToString(AvanceCliente.serializer(), r)
        assertFalse(Regex("Nota interna|Beto").containsMatchIn(json))
    }

    @Test
    fun limitaLosMovimientosYSoloListaAudienciasProgramadasDesdeHoy() {
        val muchas = (0 until 20).map { i -> acc("2026-10-${(i + 1).toString().padStart(2, '0')}") }
        fun aud(fecha: String, estado: EstadoAudiencia = EstadoAudiencia.PROGRAMADA) = Audiencia(
            id = fecha, expedienteId = "e1", fecha = d(fecha), estado = estado, tipo = TipoAudiencia.UNICA, modalidad = ModalidadAudiencia.VIRTUAL,
        )
        val r = construirAvance(
            "Estudio", exp, muchas,
            listOf(aud("2026-11-04"), aud("2026-11-10"), aud("2026-11-12", EstadoAudiencia.FRUSTRADA)),
            d("2026-11-05"),
        )
        assertEquals(MAX_MOVIMIENTOS, r.movimientos.size)
        assertEquals(listOf(d("2026-11-10")), r.audiencias.map { it.fecha })
    }

    @Test
    fun vigenciaYToken() {
        assertTrue(enlaceVigente(false, d("2026-11-05"), d("2026-11-05")))
        assertFalse(enlaceVigente(false, d("2026-11-04"), d("2026-11-05")))
        assertFalse(enlaceVigente(true, null, d("2026-11-05")))
        assertTrue(enlaceVigente(false, null, d("2026-11-05")))
        val t = generarToken()
        assertTrue(Regex("^[A-Za-z0-9_-]{43}$").matches(t), t)
        assertNotEquals(t, generarToken())
        assertEquals(sumarDias(d("2026-11-05"), 0), d("2026-11-05"))
    }
}
