package pe.expedita.application.casosuso

import pe.expedita.application.Cambios
import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.application.AccionRepo
import pe.expedita.domain.Accion
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.contenedorMemoria
import pe.expedita.testing.d
import pe.expedita.testing.ejecutar
import pe.expedita.testing.prueba
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Captura lo que editarAccion envía al repositorio */
private fun editarAccionCambios(cambios: CambiosAccion): List<String> = ejecutar {
    var enviado: List<String> = emptyList()
    val original = contenedorMemoria()
    val c = original.copy(
        acciones = object : AccionRepo by original.acciones {
            override suspend fun actualizar(id: Id, cambios: Cambios<Accion>): Accion {
                enviado = cambios.campos.keys.toList()
                return Accion(expedienteId = "", fecha = d("2026-01-01"), tipo = TipoAccion.OTRA, descripcion = "", responsable = "")
            }
        },
    )
    editarAccion(c, "x", cambios)
    enviado
}

private suspend fun preparar(): Triple<Contenedor, Expediente, Notificacion> {
    val c = contenedorMemoria()
    val exp = c.expedientes.crear(Expediente(numero = "01234-2025-0-1801-JR-LA-05", via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO))
    val n = c.notificaciones.crear(
        Notificacion(
            expedienteId = exp.id, numero = exp.numero, asunto = "Resolución 4", recibido = d("2026-11-02"), casilla = true,
            estado = EstadoNotificacion.PENDIENTE, origen = OrigenNotificacion.MANUAL,
        ),
    )
    return Triple(c, exp, n)
}

class AccionesTest {
    @Test
    fun registrarAtiendeLaNotificacionEliminarLaVuelveAAbrir() = prueba {
        val (c, exp, n) = preparar()
        val a = registrarAccion(
            c,
            RegistrarAccionCmd(
                expedienteId = exp.id, fecha = d("2026-11-03"), tipo = TipoAccion.ABSOLUCION_DE_TRASLADO,
                descripcion = "Se absolvió el traslado", responsable = "Ana", notificacionId = n.id,
            ),
        )
        assertEquals(EstadoNotificacion.ATENDIDA, c.notificaciones.obtener(n.id)?.estado)
        assertEquals(d("2026-11-03"), c.notificaciones.obtener(n.id)?.atendidaEn)
        val r = eliminarAccion(c, a)
        assertTrue(r.notificacionReabierta)
        assertEquals(EstadoNotificacion.PENDIENTE, c.notificaciones.obtener(n.id)?.estado)
        assertNull(c.notificaciones.obtener(n.id)?.atendidaEn)
        assertEquals(0, c.acciones.listar().size)
    }

    @Test
    fun editarCorrigeYValida() = prueba {
        val (c, exp) = preparar()
        val a = registrarAccion(
            c,
            RegistrarAccionCmd(expedienteId = exp.id, fecha = d("2026-11-03"), tipo = TipoAccion.ESCRITO_DE_IMPULSO, descripcion = "Texto", responsable = "Ana"),
        )
        val e = editarAccion(c, a.id, CambiosAccion(descripcion = "  Texto corregido ", cargo = Campo("")))
        assertEquals("Texto corregido", e.descripcion)
        assertNull(e.cargo)
        // No toca los campos que no se editaron
        val solo = editarAccion(c, a.id, CambiosAccion(cargo = Campo("123")))
        assertEquals("Texto corregido", solo.descripcion)
        assertEquals("Ana", solo.responsable)
        assertEquals("123", solo.cargo)
        assertEquals(listOf("cargo"), editarAccionCambios(CambiosAccion(cargo = Campo("1"))))
        assertFailsWith<ErrorDeNegocio> { editarAccion(c, a.id, CambiosAccion(descripcion = "   ")) }
        assertFailsWith<ErrorDeNegocio> { editarAccion(c, a.id, CambiosAccion(proximaFecha = Campo(d("2026-11-10")), proxima = Campo(""))) }
    }

    @Test
    fun registrarCumpleProximasCambiaEtapaYRevisionCej() = prueba {
        val (c, exp) = preparar()
        val previa = registrarAccion(
            c,
            RegistrarAccionCmd(
                expedienteId = exp.id, fecha = d("2026-11-01"), tipo = TipoAccion.ESCRITO_DE_IMPULSO, descripcion = "x", responsable = "Ana",
                proxima = "Revisar", proximaFecha = d("2026-11-08"),
            ),
        )
        registrarAccion(
            c,
            RegistrarAccionCmd(
                expedienteId = exp.id, fecha = d("2026-11-04"), tipo = TipoAccion.REVISION_EN_CEJ, descripcion = "Sin novedad",
                responsable = "Ana", etapaNueva = "Sentencia",
            ),
        )
        assertEquals(true, c.acciones.obtener(previa.id)?.proximaCumplida)
        val e = c.expedientes.obtener(exp.id)
        assertEquals("Sentencia", e?.etapa)
        assertEquals(d("2026-11-04"), e?.ultimaRevisionCej)
    }
}
