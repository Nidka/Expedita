package pe.expedita.application.casosuso

import pe.expedita.application.MensajeCorreo
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Expediente
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.contenedorMemoria
import pe.expedita.testing.d
import pe.expedita.testing.ejecutar
import pe.expedita.testing.prueba
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private fun aviso(id: String, texto: String, fecha: String = "2026-11-04T20:30:00Z") =
    MensajeCorreo(id = id, fecha = fecha, de = "SINOE <sinoe@pj.gob.pe>", asunto = "Notificación electrónica", texto = texto)

class SinoeTest {
    @Test
    fun registraCadaAvisoUnaSolaVezConSuExpedienteYLaFechaDeLima() = prueba {
        val c = contenedorMemoria()
        val exp = c.expedientes.crear(Expediente(numero = "00456-2024-0-1801-JP-LA-02", via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO))
        // 04/11 20:30 UTC = 04/11 15:30 en Lima; 05/11 03:00 UTC = 04/11 22:00 en Lima
        val mensajes = listOf(
            aviso("m1", "EXPEDIENTE N° 00456-2024-0-1801-JP-LA-02 Resolución 7"),
            aviso("m2", "Exp. 9999-2026-0-1801-JR-LA-01", "2026-11-05T03:00:00Z"),
        )

        val r1 = importarAvisosSinoe(c, mensajes)
        assertEquals(2, r1.nuevas.size)
        val deExp = r1.nuevas.first { it.numero == exp.numero }
        assertEquals(exp.id, deExp.expedienteId)
        assertEquals(true, deExp.casilla)
        assertEquals(OrigenNotificacion.GMAIL, deExp.origen)
        assertEquals("m1", deExp.origenRef)
        assertEquals(d("2026-11-04"), deExp.recibido)
        assertEquals(EstadoNotificacion.PENDIENTE, deExp.estado)
        assertEquals(d("2026-11-04"), r1.nuevas.first { it.origenRef == "m2" }.recibido)
        // El expediente desconocido se crea
        assertNotNull(c.expedientes.porNumero("09999-2026-0-1801-JR-LA-01"))

        val r2 = importarAvisosSinoe(c, mensajes)
        assertEquals(0, r2.nuevas.size)
        assertEquals(2, r2.yaRegistrados)
        assertEquals(2, c.notificaciones.listar().size)
    }

    @Test
    fun separaLosCorreosSinNumeroDeExpediente() = prueba {
        val c = contenedorMemoria()
        val r = importarAvisosSinoe(c, listOf(aviso("x", "Mantenimiento programado del SINOE el sábado")))
        assertEquals(0, r.nuevas.size)
        assertEquals(listOf("x"), r.sinNumero.map { it.id })
    }

    @Test
    fun calculaVencimientoDelActoSiElCatalogoLoIndica() = prueba {
        val c = contenedorMemoria()
        val r = registrarNotificacion(
            c,
            RegistrarNotificacionCmd(
                numero = "1234-2025-0-1801-JR-LA-05", asunto = "Resolución", recibido = d("2026-10-01"), casilla = true,
                actoId = "lab-ord:apelar-la-sentencia",
            ),
        )
        // Apelar la sentencia: 5 hábiles desde que surte efecto (2026-10-05); 08/10 es feriado
        assertEquals(d("2026-10-05"), r.notificacion.efecto)
        assertEquals(d("2026-10-13"), r.notificacion.vencimiento)
        assertNotNull(r.expedienteCreado)
        assertEquals("01234-2025-0-1801-JR-LA-05", r.notificacion.numero)
        assertNull(c.expedientes.porNumero("no-existe"))
    }
}
