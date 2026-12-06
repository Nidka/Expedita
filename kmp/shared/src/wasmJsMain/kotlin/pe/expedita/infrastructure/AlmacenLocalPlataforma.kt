package pe.expedita.infrastructure

import kotlin.js.JsString
import kotlin.js.toJsString

@JsFun("(k) => globalThis.localStorage.getItem(k)")
private external fun lsGet(k: JsString): JsString?

@JsFun("(k, v) => globalThis.localStorage.setItem(k, v)")
private external fun lsSet(k: JsString, v: JsString)

@JsFun("(k) => globalThis.localStorage.removeItem(k)")
private external fun lsRemove(k: JsString)

@JsFun("() => globalThis.localStorage.length")
private external fun lsLength(): Int

@JsFun("(i) => globalThis.localStorage.key(i)")
private external fun lsKey(i: Int): JsString?

/** localStorage del navegador. Si no está disponible (navegación privada, cuota), se sigue en memoria. */
class AlmacenLocalStorage : AlmacenLocal {
    private val respaldo = AlmacenEnMemoria()

    override fun leer(clave: String): String? =
        try {
            lsGet(clave.toJsString())?.toString()
        } catch (_: Throwable) {
            respaldo.leer(clave)
        }

    override fun escribir(clave: String, valor: String) {
        try {
            lsSet(clave.toJsString(), valor.toJsString())
        } catch (_: Throwable) {
            respaldo.escribir(clave, valor)
        }
    }

    override fun quitar(clave: String) {
        try {
            lsRemove(clave.toJsString())
        } catch (_: Throwable) {
            respaldo.quitar(clave)
        }
    }

    override fun claves(): List<String> =
        try {
            (0 until lsLength()).mapNotNull { lsKey(it)?.toString() }
        } catch (_: Throwable) {
            respaldo.claves()
        }
}

actual fun almacenLocalPlataforma(): AlmacenLocal = AlmacenLocalStorage()
