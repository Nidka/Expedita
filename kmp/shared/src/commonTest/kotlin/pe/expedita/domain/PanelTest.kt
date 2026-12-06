package pe.expedita.domain

import pe.expedita.domain.agenda.Contexto
import pe.expedita.domain.agenda.indiceUltimaAccion
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.FERIADOS_NACIONALES
import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals

private val HOY = d("2026-11-05")

private fun exp(id: String, estado: EstadoExpediente = EstadoExpediente.ACTIVO, etapa: String = "Postulatoria", materia: String = "BENEFICIOS SOCIALES") =
    Expediente(id = id, numero = id, via = ViaId.LAB_ORD, estado = estado, materia = materia, etapa = etapa, creadoEn = "2026-01-01T00:00:00Z")

private fun acc(expedienteId: String, fecha: String, responsable: String = "Ana") =
    Accion(id = expedienteId + fecha, expedienteId = expedienteId, fecha = d(fecha), responsable = responsable, tipo = TipoAccion.ESCRITO_DE_IMPULSO, descripcion = "")

private fun notif(id: String, estado: EstadoNotificacion, vencimiento: String) = Notificacion(
    id = id, estado = estado, vencimiento = d(vencimiento), numero = "", asunto = "", recibido = d("2026-10-01"), casilla = false, origen = OrigenNotificacion.MANUAL,
)

class PanelTest {
    private val expedientes = listOf(
        exp("e1"),
        exp("e2", etapa = "Sentencia", materia = "Despido"),
        exp("e3"),
        exp("e4", estado = EstadoExpediente.ARCHIVADO),
    )
    private val acciones = listOf(acc("e1", "2026-11-02"), acc("e2", "2026-09-01", "Beto"), acc("e1", "2026-08-20"))
    private val notificaciones = listOf(
        notif("n1", EstadoNotificacion.PENDIENTE, "2026-11-09"),
        notif("n2", EstadoNotificacion.PENDIENTE, "2026-11-01"),
        notif("n3", EstadoNotificacion.ATENDIDA, "2026-11-06"),
    )
    private val audiencias = listOf(
        Audiencia(id = "a1", estado = EstadoAudiencia.PROGRAMADA, fecha = d("2026-11-20"), expedienteId = "", tipo = TipoAudiencia.OTRA, modalidad = ModalidadAudiencia.VIRTUAL),
    )
    private val ctx = Contexto(HOY, CalendarioHabil(FERIADOS_NACIONALES), 30)
    private val p = calcularPanel(DatosReporte(acciones, notificaciones, audiencias, expedientes), ctx, indiceUltimaAccion(acciones))

    @Test
    fun indicadoresSoloDeActivos() {
        assertEquals(IndicadoresPanel(activos = 3, impulsados30 = 1, porcentajeImpulsados = 33, sinMovimiento = 2, plazosSemana = 1, vencidos = 1, audiencias30 = 1), p.indicadores)
    }

    @Test
    fun agrupaPorEtapaMateriaYAntiguedad() {
        assertEquals(FilaConteo("Postulatoria", 2), p.porEtapa[0])
        assertEquals(listOf("Beneficios sociales", "Despido"), p.porMateria.map { it.clave })
        assertEquals(3, p.antiguedad.sumOf { it.n })
        assertEquals("e3", p.masQuietos[0].id) // sin acciones desde su creación
    }

    @Test
    fun doceSemanasConLaActualAlFinal() {
        assertEquals(12, p.semanas.size)
        assertEquals(SemanaConteo(d("2026-11-02"), 1), p.semanas.last())
    }
}
