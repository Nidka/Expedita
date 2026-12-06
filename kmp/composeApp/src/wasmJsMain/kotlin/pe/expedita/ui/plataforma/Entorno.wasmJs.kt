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

@JsFun(
    """() => {
        const l = globalThis.location, h = l.hash || '';
        if (h.startsWith('#/')) return h.slice(1);
        // Enlace de recuperación que cayó en otra ruta (p. ej. el Site URL de Supabase): llévalo a «Mi cuenta».
        if (/[#&]type=recovery(&|$)/.test(h) || /[?&]type=recovery(&|$)/.test(l.search)) return '/cuenta?recuperar=1';
        // Ruta + consulta (+ hash, salvo que traiga credenciales de Supabase: las consume la biblioteca de autenticación).
        const credenciales = /(access_token|refresh_token|error_description|provider_token)=/.test(h);
        return l.pathname + l.search + (h && !credenciales ? h : '');
    }""",
)
private external fun rutaInicialJs(): JsString

actual fun rutaInicial(): String = rutaInicialJs().toString()

@JsFun("() => (globalThis.matchMedia && globalThis.matchMedia('(prefers-reduced-motion: reduce)').matches) ? 1 : 0")
private external fun reducirMovimientoJs(): Int

actual fun prefiereReducirMovimiento(): Boolean = reducirMovimientoJs() == 1
