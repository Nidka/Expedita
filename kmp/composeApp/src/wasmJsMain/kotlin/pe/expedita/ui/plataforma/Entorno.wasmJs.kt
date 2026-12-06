package pe.expedita.ui.plataforma

import kotlin.js.JsString
import kotlin.js.toJsString

@JsFun("() => globalThis.location.origin")
private external fun origenJs(): JsString

@JsFun(
    "(ext, cb) => { const i = document.createElement('input'); i.type = 'file'; i.accept = ext; " +
        "i.onchange = async () => { const f = i.files[0]; if (!f) return; const buf = await f.arrayBuffer(); " +
        "globalThis.__expeditaArchivo = new Uint8Array(buf); globalThis.__expeditaNombre = f.name; cb(); }; i.click(); }",
)
private external fun abrirSelectorJs(ext: JsString, cb: () -> Unit)

@JsFun("() => globalThis.__expeditaArchivo.length")
private external fun largoJs(): Int

@JsFun("(i) => globalThis.__expeditaArchivo[i]")
private external fun byteJs(i: Int): Int

@JsFun("() => globalThis.__expeditaNombre")
private external fun nombreJs(): JsString

actual fun origenApp(): String = origenJs().toString()

actual val seleccionarArchivoDisponible: Boolean = true

actual fun seleccionarArchivo(extensiones: String, alElegir: (nombre: String, bytes: ByteArray) -> Unit) {
    abrirSelectorJs(extensiones.toJsString()) {
        val n = largoJs()
        val bytes = ByteArray(n) { byteJs(it).toByte() }
        alElegir(nombreJs().toString(), bytes)
    }
}

@JsFun("() => { const h = globalThis.location.hash || ''; return h.startsWith('#/') ? h.slice(1) : globalThis.location.pathname; }")
private external fun rutaInicialJs(): JsString

actual fun rutaInicial(): String = rutaInicialJs().toString()
