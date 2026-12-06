package pe.expedita.infrastructure

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import pe.expedita.application.CanalCambios
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.Accion
import pe.expedita.application.Cambios
import pe.expedita.testing.contenedorMemoria
import pe.expedita.testing.d
import pe.expedita.testing.prueba
import kotlin.test.Test
import kotlin.test.assertEquals

class CambiosLocalesTest {
    private fun accion() = Accion(expedienteId = "e1", fecha = d("2026-11-05"), tipo = TipoAccion.OTRA, descripcion = "x", responsable = "r")

    @Test
    fun avisaAlEscribirYNoAlLeer() = prueba {
        val c = conCambiosLocales(contenedorMemoria().copy(cambios = object : CanalCambios {
            override fun suscribir(tablas: List<String>): Flow<String> = kotlinx.coroutines.flow.emptyFlow()
        }))
        val vistos = ArrayList<String>()
        val alcance = CoroutineScope(Dispatchers.Unconfined)
        alcance.launch { c.cambios.suscribir(listOf("acciones")).collect { vistos.add(it) } }
        c.acciones.listar()
        assertEquals(emptyList(), vistos)
        val creada = c.acciones.crear(accion())
        assertEquals(listOf("acciones"), vistos)
        c.acciones.actualizar(creada.id, Cambios<Accion>().fijar("descripcion", "y"))
        c.acciones.eliminar(creada.id)
        assertEquals(listOf("acciones", "acciones", "acciones"), vistos)
        assertEquals(emptyList(), c.acciones.listar())
        alcance.cancel()
    }

    @Test
    fun ignoraTablasNoSuscritasYMezclaLosCambiosRemotos() = prueba {
        val remoto = MutableSharedFlow<String>(extraBufferCapacity = 8)
        val base = contenedorMemoria().let { it.copy(cambios = object : CanalCambios {
            override fun suscribir(tablas: List<String>): Flow<String> = remoto
        }) }
        val c = conCambiosLocales(base)
        val vistos = ArrayList<String>()
        val alcance = CoroutineScope(Dispatchers.Unconfined)
        alcance.launch { c.cambios.suscribir(listOf("expedientes")).collect { vistos.add(it) } }
        c.acciones.crear(accion())
        assertEquals(emptyList(), vistos)
        remoto.emit("expedientes")
        assertEquals(listOf("expedientes"), vistos)
        alcance.cancel()
    }
}
