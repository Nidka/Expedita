package pe.expedita.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Ordena las recargas de las tablas del estudio:
 * - los avisos de cambio se agrupan durante [esperaMs], para no recargar en ráfaga;
 * - tablas distintas se cargan a la vez; una misma tabla, de a una, para que una respuesta vieja no pise a una nueva;
 * - un aviso nuevo nunca cancela una recarga en curso.
 *
 * Se usa desde un solo hilo (el de la interfaz).
 */
class ColaRecargas(
    private val scope: CoroutineScope,
    private val esperaMs: Long = 120,
    private val cargar: suspend (tabla: String) -> Unit,
) {
    private val turnos = HashMap<String, Mutex>()
    private val enEspera = HashSet<String>()
    private val avisadas = LinkedHashSet<String>()
    private var temporizador: Job? = null

    /** Anota que [tabla] cambió; se recarga cuando pase la ráfaga. */
    fun avisar(tabla: String) {
        avisadas.add(tabla)
        temporizador?.cancel()
        temporizador = scope.launch {
            delay(esperaMs)
            val lote = avisadas.toList()
            avisadas.clear()
            // En el alcance general, no en este trabajo: el próximo aviso cancela solo la espera
            for (t in lote) scope.launch { intentar { recargar(t) } }
        }
    }

    /** Recarga una tabla. Si ya hay otra recarga suya por empezar, esa traerá también este cambio. */
    suspend fun recargar(tabla: String) {
        if (!enEspera.add(tabla)) {
            // Se espera el turno para volver con los datos ya cargados
            turnos.getValue(tabla).withLock { }
            return
        }
        val turno = turnos.getOrPut(tabla) { Mutex() }
        var salio = false
        try {
            turno.withLock {
                enEspera.remove(tabla)
                salio = true
                cargar(tabla)
            }
        } finally {
            if (!salio) enEspera.remove(tabla)
        }
    }

    /** Recarga varias tablas a la vez. Si alguna falla, las demás terminan y se lanza el primer error. */
    suspend fun recargarTodas(tablas: List<String>) {
        val fallos = supervisorScope { tablas.map { t -> async { intentar { recargar(t) } } }.awaitAll() }
        fallos.firstNotNullOfOrNull { it }?.let { throw it }
    }

    private suspend fun intentar(bloque: suspend () -> Unit): Exception? = try {
        bloque()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        e
    }
}
