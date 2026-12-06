package pe.expedita.infrastructure

import android.content.Context
import android.content.SharedPreferences

private var preferencias: SharedPreferences? = null

/**
 * Debe llamarse una vez desde la aplicación Android (p. ej. en `MainActivity.onCreate`, antes de `setContent`),
 * porque SharedPreferences necesita un [Context].
 */
fun inicializarAlmacenAndroid(context: Context) {
    preferencias = context.applicationContext.getSharedPreferences("expedita", Context.MODE_PRIVATE)
}

/** SharedPreferences de Android. Si no se inicializó, se sigue en memoria. */
class AlmacenSharedPreferences(private val prefs: SharedPreferences) : AlmacenLocal {
    override fun leer(clave: String): String? = prefs.getString(clave, null)

    override fun escribir(clave: String, valor: String) {
        prefs.edit().putString(clave, valor).apply()
    }

    override fun quitar(clave: String) {
        prefs.edit().remove(clave).apply()
    }

    override fun claves(): List<String> = prefs.all.keys.toList()
}

actual fun almacenLocalPlataforma(): AlmacenLocal = preferencias?.let { AlmacenSharedPreferences(it) } ?: AlmacenEnMemoria()
