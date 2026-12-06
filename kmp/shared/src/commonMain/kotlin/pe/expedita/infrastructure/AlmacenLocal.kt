package pe.expedita.infrastructure

/**
 * Almacenamiento clave → texto que sobrevive a recargas (localStorage en el navegador).
 * Lo usa el modo demo para guardar sus datos; no guarda secretos.
 */
interface AlmacenLocal {
    fun leer(clave: String): String?
    fun escribir(clave: String, valor: String)
    fun quitar(clave: String)
    fun claves(): List<String>
}

/** Almacén volátil: sirve de valor por defecto y para las pruebas. */
class AlmacenEnMemoria : AlmacenLocal {
    private val datos = LinkedHashMap<String, String>()
    override fun leer(clave: String): String? = datos[clave]
    override fun escribir(clave: String, valor: String) {
        datos[clave] = valor
    }

    override fun quitar(clave: String) {
        datos.remove(clave)
    }

    override fun claves(): List<String> = datos.keys.toList()
}

/**
 * Almacén persistente de la plataforma: localStorage en wasmJs.
 * TODO: Android (SharedPreferences/DataStore) e iOS (NSUserDefaults) usan memoria por ahora.
 */
expect fun almacenLocalPlataforma(): AlmacenLocal
