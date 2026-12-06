package pe.expedita.ui.plataforma

import android.content.Intent
import androidx.activity.ComponentActivity

/**
 * Registro de la Activity actual y del enlace con que se abrió la app.
 * `MainActivity` lo inicializa en `onCreate`, le pasa cada `Intent` nuevo (`onNewIntent`) y lo libera en `onDestroy`.
 */
private object RegistroAndroid {
    var activity: ComponentActivity? = null
    var ruta: String = ""
    var enlaceAuth: String? = null
    var contador: Int = 0
}

internal fun activityActual(): ComponentActivity? = RegistroAndroid.activity

internal fun siguienteClaveResultado(): String = "expedita-resultado-${RegistroAndroid.contador++}"

/** Llamar desde `MainActivity.onCreate` (antes de `setContent`). */
fun inicializarPlataformaAndroid(activity: ComponentActivity) {
    RegistroAndroid.activity = activity
    procesarIntentAndroid(activity.intent)
}

/** Llamar desde `MainActivity.onDestroy` para no retener la Activity. */
fun liberarPlataformaAndroid(activity: ComponentActivity) {
    if (RegistroAndroid.activity === activity) RegistroAndroid.activity = null
}

/**
 * Interpreta el enlace del [intent]:
 * - `https://<dominio público>/avance/<token>` o `/privacidad` pasan a [rutaInicial];
 * - `expedita://...` (retorno de Supabase Auth) queda en [enlaceAuthPendiente].
 * [rutaInicial] se lee al arrancar la UI, así que un enlace recibido con la app ya abierta (`onNewIntent`)
 * solo se aplica en el siguiente arranque en frío.
 */
fun procesarIntentAndroid(intent: Intent?) {
    val uri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return
    when (uri.scheme) {
        "https", "http" -> {
            val path = uri.path.orEmpty()
            if (path.startsWith("/avance/") || path == "/privacidad") RegistroAndroid.ruta = path
        }
        "expedita" -> RegistroAndroid.enlaceAuth = uri.toString()
    }
}

/** Último enlace `expedita://...` recibido (para importar la sesión de Supabase), o null. */
fun enlaceAuthPendiente(): String? = RegistroAndroid.enlaceAuth

internal fun rutaDeEnlaceAndroid(): String = RegistroAndroid.ruta
