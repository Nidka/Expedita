package pe.expedita.application

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ColaRecargasTest {
    @Test
    fun unAvisoNuevoNoCancelaLaRecargaEnCurso() = runBlocking {
        val puerta = CompletableDeferred<Unit>()
        val terminadas = ArrayList<String>()
        val cola = ColaRecargas(this, esperaMs = 5) { t ->
            if (t == "acciones") puerta.await()
            terminadas.add(t)
        }
        cola.avisar("acciones")
        delay(40)
        cola.avisar("expedientes")
        delay(40)
        assertEquals(listOf("expedientes"), terminadas)
        puerta.complete(Unit)
        delay(20)
        assertEquals(listOf("expedientes", "acciones"), terminadas)
    }

    @Test
    fun laRafagaRecargaUnaSolaVez() = runBlocking {
        var n = 0
        val cola = ColaRecargas(this, esperaMs = 20) { n++ }
        repeat(10) { cola.avisar("acciones") }
        delay(80)
        assertEquals(1, n)
    }

    @Test
    fun unaMismaTablaVaDeAUnaYLosQueEsperanCompartenRecarga() = runBlocking {
        val puerta = CompletableDeferred<Unit>()
        var activas = 0
        var maximo = 0
        var n = 0
        val cola = ColaRecargas(this) {
            activas++
            n++
            maximo = maxOf(maximo, activas)
            puerta.await()
            yield()
            activas--
        }
        val pedidos = List(5) { launch { cola.recargar("acciones") } }
        delay(20)
        puerta.complete(Unit)
        withTimeout(2_000) { pedidos.forEach { it.join() } }
        assertEquals(1, maximo)
        // La que estaba en curso y una más, que ya trae los cambios de las otras cuatro
        assertEquals(2, n)
    }

    @Test
    fun cargaTodasALaVezYUnFalloNoDetieneALasDemas() = runBlocking {
        val hechas = ArrayList<String>()
        val inicio = System.nanoTime()
        val cola = ColaRecargas(this) { t ->
            delay(100)
            if (t == "b") throw ErrorDeNegocio("falló b")
            hechas.add(t)
        }
        val e = assertFailsWith<ErrorDeNegocio> { cola.recargarTodas(listOf("a", "b", "c", "d", "e", "f")) }
        assertEquals("falló b", e.message)
        assertEquals(setOf("a", "c", "d", "e", "f"), hechas.toSet())
        assert((System.nanoTime() - inicio) / 1_000_000 < 450) { "se cargaron en serie" }
    }
}
