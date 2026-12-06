package pe.expedita.testing

import kotlinx.datetime.LocalDate
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/** Fecha ISO corta para las pruebas. */
fun d(s: String): LocalDate = LocalDate.parse(s)

/**
 * Ejecuta un bloque `suspend` hasta terminar. Sirve para los adaptadores en memoria, que nunca se
 * suspenden de verdad; evita depender de kotlinx-coroutines-test y funciona igual en JVM, Wasm e iOS.
 */
fun <T> ejecutar(bloque: suspend () -> T): T {
    var resultado: Result<T>? = null
    bloque.startCoroutine(Continuation(EmptyCoroutineContext) { resultado = it })
    val r = checkNotNull(resultado) { "El bloque se suspendió: no se puede ejecutar de forma síncrona" }
    return r.getOrThrow()
}

/** Para métodos `@Test` (deben devolver Unit): ejecuta el bloque y descarta su resultado. */
fun prueba(bloque: suspend () -> Any?) {
    ejecutar(bloque)
}
