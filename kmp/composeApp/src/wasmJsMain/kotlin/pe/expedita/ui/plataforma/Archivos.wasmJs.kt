package pe.expedita.ui.plataforma

import kotlin.io.encoding.Base64
import kotlin.js.JsString
import kotlin.js.toJsString

@JsFun(
    """(nombre, mime, b64) => {
        const bin = atob(b64);
        const datos = new Uint8Array(bin.length);
        for (let i = 0; i < bin.length; i++) datos[i] = bin.charCodeAt(i);
        const url = URL.createObjectURL(new Blob([datos], { type: mime }));
        const a = document.createElement('a');
        a.href = url;
        a.download = nombre;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 10000);
    }""",
)
private external fun descargarBlob(nombre: JsString, mime: JsString, base64: JsString)

actual fun guardarArchivo(nombre: String, mime: String, bytes: ByteArray): Boolean =
    try {
        descargarBlob(nombre.toJsString(), mime.toJsString(), Base64.encode(bytes).toJsString())
        true
    } catch (_: Throwable) {
        false
    }
