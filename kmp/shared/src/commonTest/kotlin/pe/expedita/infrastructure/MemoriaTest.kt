package pe.expedita.infrastructure

import pe.expedita.application.Cambios
import pe.expedita.domain.Expediente
import pe.expedita.infrastructure.supabase.ConfigExpedita
import pe.expedita.testing.prueba
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MemoriaTest {
    @Test
    fun laDemoSiembraDatosYSeGuardaEnElAlmacen() = prueba {
        val almacen = AlmacenEnMemoria()
        val c = crearContenedor(null, almacen)
        assertEquals(4, c.expedientes.listar().size)
        assertEquals(1, c.audiencias.listar().size)
        assertEquals(1, c.notificaciones.listar().size)
        // Una segunda carga con el mismo almacén recupera lo guardado (y no vuelve a sembrar)
        val e = c.expedientes.listar().first()
        c.expedientes.actualizar(e.id, Cambios<Expediente>().fijar("notas", "hola"))
        val c2 = crearContenedor(ConfigExpedita(), almacen)
        assertEquals(4, c2.expedientes.listar().size)
        assertEquals("hola", c2.expedientes.obtener(e.id)?.notas)
    }

    @Test
    fun sinSupabaseConfiguradoEsModoDemo() = prueba {
        val c = crearContenedor(ConfigExpedita(supabaseUrl = "https://x.supabase.co", supabaseAnonKey = ""), AlmacenEnMemoria())
        assertEquals("Usuario demo", c.auth.sesionActual()?.miembro?.nombre)
    }

    @Test
    fun noPermiteNumerosDuplicadosYGeneraIdsDistintos() = prueba {
        val c = crearContenedor(null, AlmacenEnMemoria())
        val primero = c.expedientes.listar().first()
        val r = runCatching { c.expedientes.crear(primero.copy(id = "")) }
        assertTrue(r.isFailure)
        assertNotEquals(c.expedientes.listar()[0].id, c.expedientes.listar()[1].id)
    }

    @Test
    fun enlacesDeClienteFuncionanEnMemoria() = prueba {
        val c = crearContenedor(null, AlmacenEnMemoria())
        val exp = c.expedientes.listar().first()
        val enlace = c.enlaces.crear(exp.id)
        assertEquals(exp.numero, c.enlaces.avance(enlace.token).numero)
        c.enlaces.revocar(enlace.id)
        assertTrue(runCatching { c.enlaces.avance(enlace.token) }.isFailure)
    }
}
