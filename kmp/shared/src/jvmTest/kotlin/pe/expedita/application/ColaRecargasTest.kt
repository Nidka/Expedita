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
    /** Espera al hecho, no a un tiempo fijo: con la PC ocupada las esperas cortas fallan sin motivo */
    private suspend fun esperar(cumple: () -> Boolean) = withTimeout(10_000) { while (!cumple()) delay(2) }

    @Test
    fun unAvisoNuevoNoCancelaLaRecargaEnCurso() = runBlocking {
        val puerta = CompletableDeferred<Unit>()
        val empezadas = ArrayList<String>()
        val terminadas = ArrayList<String>()
        val cola = ColaRecargas(this, esperaMs = 5) { t ->
            empezadas.add(t)
            if (t == "acciones") puerta.await()
            terminadas.add(t)
        }
        cola.avisar("acciones")
        esperar { "acciones" in empezadas }
        cola.avisar("expedientes")
        esperar { terminadas.isNotEmpty() }
        assertEquals(listOf("expedientes"), terminadas)
        puerta.complete(Unit)
        esperar { terminadas.size == 2 }
        assertEquals(listOf("expedientes", "acciones"), terminadas)
    }

    @Test
    fun laRafagaRecargaUnaSolaVez() = runBlocking {
        var n = 0
        val cola = ColaRecargas(this, esperaMs = 20) { n++ }
        repeat(10) { cola.avisar("acciones") }
        esperar { n > 0 }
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
        var pedidas = 0
        val pedidos = List(5) { launch { pedidas++; cola.recargar("acciones") } }
        esperar { pedidas == 5 }
        puerta.complete(Unit)
        withTimeout(2_000) { pedidos.forEach { it.join() } }
        assertEquals(1, maximo)
        // La que estaba en curso y una más, que ya trae los cambios de las otras cuatro
        assertEquals(2, n)
    }

    @Test
    fun cargaTodasALaVezYUnFalloNoDetieneALasDemas() = runBlocking {
        val hechas = ArrayList<String>()
        var empezadas = 0
        val cola = ColaRecargas(this) { t ->
            empezadas++
            // Ninguna termina hasta que empiezan todas: en serie se quedaría esperando
            esperar { empezadas == 6 }
            if (t == "b") throw ErrorDeNegocio("falló b")
            hechas.add(t)
        }
        val e = assertFailsWith<ErrorDeNegocio> { cola.recargarTodas(listOf("a", "b", "c", "d", "e", "f")) }
        assertEquals("falló b", e.message)
        assertEquals(setOf("a", "c", "d", "e", "f"), hechas.toSet())
    }
}
