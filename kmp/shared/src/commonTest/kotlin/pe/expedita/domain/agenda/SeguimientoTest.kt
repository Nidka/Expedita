package pe.expedita.domain.agenda

import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.FERIADOS_NACIONALES
import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val cal = CalendarioHabil(FERIADOS_NACIONALES)

private fun exp(id: String, estado: EstadoExpediente = EstadoExpediente.ACTIVO, ultimaRevisionCej: kotlinx.datetime.LocalDate? = null) =
    Expediente(id = id, orgId = "o", numero = "0000$id-2025-0-1801-JR-LA-01", via = ViaId.LAB_ORD, estado = estado, ultimaRevisionCej = ultimaRevisionCej)

class SeguimientoTest {
    @Test
    fun proponeLaProximaAccionEnDiasHabilesSaltandoFinDeSemana() {
        // viernes 6 nov 2026 + 5 hábiles = viernes 13 nov
        assertEquals(
            PropuestaSeguimiento("Revisar si el juzgado proveyó el escrito", d("2026-11-13"), 5),
            proponerSeguimiento(TipoAccion.ESCRITO_DE_IMPULSO, d("2026-11-06"), cal),
        )
    }

    @Test
    fun noProponeNadaParaTiposSinSeguimientoHabitual() {
        assertNull(proponerSeguimiento(TipoAccion.REVISION_EN_CEJ, d("2026-11-06"), cal))
        assertNull(proponerSeguimiento(TipoAccion.OTRA, d("2026-11-06"), cal))
    }
}

class ColaRondaTest {
    @Test
    fun poneNuncaRevisadosPrimeroLuegoLosMasAntiguosYOmiteRecientesYArchivados() {
        val cola = colaRonda(
            listOf(
                exp("1", ultimaRevisionCej = d("2026-11-04")), // hace 2 días: fuera
                exp("2", ultimaRevisionCej = d("2026-10-01")),
                exp("3"), // nunca
                exp("4", ultimaRevisionCej = d("2026-10-20")),
                exp("5", estado = EstadoExpediente.ARCHIVADO),
            ),
            d("2026-11-06"),
            7,
        )
        assertEquals(listOf("3", "2", "4"), cola.map { it.exp.id })
        assertNull(cola[0].dias)
        assertEquals(36, cola[1].dias)
    }
}
