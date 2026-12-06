package pe.expedita.domain

import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals

private fun exp(id: String, cliente: String) = Expediente(id = id, cliente = cliente, numero = id, via = ViaId.OTRA, estado = EstadoExpediente.ACTIVO)

private fun acc(expedienteId: String, fecha: String, responsable: String, tipo: TipoAccion = TipoAccion.ESCRITO_DE_IMPULSO) =
    Accion(id = "$expedienteId-$fecha-$responsable", expedienteId = expedienteId, fecha = d(fecha), responsable = responsable, tipo = tipo, descripcion = "")

private fun notif(expedienteId: String, vencimiento: String, atendidaEn: String) = Notificacion(
    id = "$expedienteId$atendidaEn", expedienteId = expedienteId, estado = EstadoNotificacion.ATENDIDA, vencimiento = d(vencimiento),
    atendidaEn = d(atendidaEn), numero = "", asunto = "", recibido = d("2026-10-01"), casilla = false, origen = OrigenNotificacion.MANUAL,
)

private val datos = DatosReporte(
    expedientes = listOf(exp("e1", "María Pérez"), exp("e2", "Juan Torres")),
    acciones = listOf(
        acc("e1", "2026-11-02", "Ana"),
        acc("e1", "2026-11-03", "Ana", TipoAccion.REVISION_EN_CEJ),
        acc("e2", "2026-11-05", "Beto"),
        acc("e2", "2026-10-20", "Beto"), // fuera del periodo
    ),
    notificaciones = listOf(notif("e1", "2026-11-04", "2026-11-03"), notif("e2", "2026-11-02", "2026-11-04")),
    audiencias = emptyList(),
)

class ReportesTest {
    @Test
    fun cuentaPorResponsableTipoClienteYSemanaDentroDelPeriodo() {
        val r = calcularReporte(datos, FiltrosReporte(d("2026-11-01"), d("2026-11-08")))
        assertEquals(3, r.indicadores.acciones)
        assertEquals(2, r.indicadores.expedientesImpulsados)
        assertEquals(2, r.indicadores.notificacionesAtendidas)
        assertEquals(50, r.indicadores.aTiempo)
        assertEquals(listOf(FilaConteo("Ana", 2), FilaConteo("Beto", 1)), r.porResponsable)
        assertEquals(FilaCliente("María Pérez", 2, 1, d("2026-11-03")), r.porCliente[0])
        // 01/11/2026 es domingo: su semana empieza el lunes 26/10
        assertEquals(listOf(SemanaConteo(d("2026-10-26"), 0), SemanaConteo(d("2026-11-02"), 3)), r.porSemana)
    }

    @Test
    fun filtraPorResponsableYPorCliente() {
        assertEquals(1, calcularReporte(datos, FiltrosReporte(d("2026-11-01"), d("2026-11-30"), responsable = "Beto")).indicadores.acciones)
        assertEquals(2, calcularReporte(datos, FiltrosReporte(d("2026-11-01"), d("2026-11-30"), cliente = "María Pérez")).indicadores.acciones)
    }

    @Test
    fun periodos() {
        assertEquals(d("2026-11-02"), lunesDe(d("2026-11-05")))
        assertEquals(RangoFechas(d("2025-12-01"), d("2025-12-31")), rangoDePeriodo(Periodo.MES_ANTERIOR, d("2026-01-15")))
        assertEquals(RangoFechas(d("2026-10-07"), d("2026-11-05")), rangoDePeriodo(Periodo.DIAS_30, d("2026-11-05")))
        assertEquals(RangoFechas(d("2026-11-01"), d("2026-11-05")), rangoDePeriodo(Periodo.ESTE_MES, d("2026-11-05")))
        assertEquals(RangoFechas(d("2026-01-01"), d("2026-11-05")), rangoDePeriodo(Periodo.ESTE_ANIO, d("2026-11-05")))
    }
}
