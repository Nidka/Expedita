package pe.expedita.domain

import pe.expedita.domain.agenda.Contexto
import pe.expedita.domain.agenda.Snapshot
import pe.expedita.domain.agenda.calcularPendientes
import pe.expedita.domain.agenda.estadoMovimiento
import pe.expedita.domain.agenda.indiceUltimaAccion
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.FERIADOS_NACIONALES
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.shared.sumarDias
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/**
 * RNF-10: las vistas deben responder con hasta 1,000 expedientes. Se mide el cálculo más pesado
 * de cada vista con un volumen 5 veces mayor que el actual (181 expedientes).
 */
private val HOY = d("2026-11-05")
private const val N_EXP = 1000
private const val N_ACC = 20000

private val expedientes = List(N_EXP) { i ->
    Expediente(
        id = "e$i",
        numero = "${i.toString().padStart(5, '0')}-2026-0-1801-JR-LA-01",
        codigo = "LA-$i",
        via = if (i % 3 != 0) ViaId.LAB_ORD else ViaId.CIV_CON,
        estado = if (i % 10 != 0) EstadoExpediente.ACTIVO else EstadoExpediente.ARCHIVADO,
        cliente = "Cliente ${i % 300}",
        creadoEn = "2025-01-01T00:00:00Z",
    )
}
private val acciones = List(N_ACC) { i ->
    Accion(
        id = "a$i",
        expedienteId = "e${(i * 7919) % N_EXP}",
        fecha = sumarDias(HOY, -((i * 31) % 400)),
        tipo = TipoAccion.ESCRITO_DE_IMPULSO,
        descripcion = "",
        responsable = listOf("Ana", "Beto", "Carla", "Dani")[i % 4],
        proxima = if (i % 5 != 0) null else "Revisar",
        proximaFecha = if (i % 5 != 0) null else sumarDias(HOY, (i % 20) - 10),
        proximaCumplida = i % 3 == 0,
    )
}
private val notificaciones = List(400) { i ->
    Notificacion(
        id = "n$i",
        expedienteId = "e$i",
        estado = if (i % 2 != 0) EstadoNotificacion.PENDIENTE else EstadoNotificacion.ATENDIDA,
        vencimiento = sumarDias(HOY, (i % 30) - 10),
        atendidaEn = if (i % 2 != 0) null else sumarDias(HOY, -(i % 60)),
        asunto = "Resolución",
        numero = "",
        recibido = HOY,
        casilla = false,
        origen = OrigenNotificacion.MANUAL,
    )
}
private val audiencias = emptyList<Audiencia>()

private fun medir(fn: () -> Any?): Double {
    fn() // calentamiento
    val t = TimeSource.Monotonic.markNow()
    repeat(5) { fn() }
    return t.elapsedNow().inWholeMicroseconds / 1000.0 / 5
}

class RendimientoTest {
    private val ctx = Contexto(HOY, CalendarioHabil(FERIADOS_NACIONALES), 30)

    @Test
    fun hoyEnMenosDe100ms() {
        val ms = medir { calcularPendientes(Snapshot(expedientes, acciones, notificaciones, audiencias, emptyList()), ctx) }
        assertTrue(ms < 100, "tardó $ms ms")
    }

    @Test
    fun listaDeExpedientesConDiasSinMovimientoEnMenosDe50ms() {
        val ms = medir {
            val indice = indiceUltimaAccion(acciones)
            expedientes.map { estadoMovimiento(it, indice, ctx) }
        }
        assertTrue(ms < 50, "tardó $ms ms")
    }

    @Test
    fun reportesDelAnioEnMenosDe100ms() {
        val ms = medir { calcularReporte(DatosReporte(acciones, notificaciones, audiencias, expedientes), FiltrosReporte(d("2026-01-01"), HOY)) }
        assertTrue(ms < 100, "tardó $ms ms")
    }

    @Test
    fun elIndiceDaLoMismoQueRecorrerTodasLasAcciones() {
        val indice = indiceUltimaAccion(acciones)
        for (e in expedientes.take(50)) assertEquals(estadoMovimiento(e, indice, ctx), estadoMovimiento(e, acciones, ctx))
    }
}
