package pe.expedita.infrastructure

import platform.Foundation.NSUserDefaults

/** NSUserDefaults de iOS. Solo se tocan las claves de Expedita (prefijo propio) para no mezclar con el sistema. */
class AlmacenUserDefaults(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : AlmacenLocal {
    private val prefijo = "expedita."

    override fun leer(clave: String): String? = defaults.stringForKey(prefijo + clave)

    override fun escribir(clave: String, valor: String) {
        defaults.setObject(valor, forKey = prefijo + clave)
    }

    override fun quitar(clave: String) {
        defaults.removeObjectForKey(prefijo + clave)
    }

    override fun claves(): List<String> =
        defaults.dictionaryRepresentation().keys
            .mapNotNull { (it as? String)?.takeIf { k -> k.startsWith(prefijo) }?.removePrefix(prefijo) }
}

actual fun almacenLocalPlataforma(): AlmacenLocal = AlmacenUserDefaults()
