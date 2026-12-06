package pe.expedita.infrastructure.supabase

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import pe.expedita.application.Cambios

/**
 * Conversión entre las entidades del dominio y las filas de PostgreSQL.
 * Las entidades ya serializan con los nombres de columna (snake_case), así que aquí solo hay que
 * ajustar los valores: al insertar se omiten los valores por defecto (id, org_id, fechas…) para que
 * apliquen los de la base; `""` se guarda como null; `hora` se recorta a HH:MM y los montos llegan como número.
 */
internal val JSON_FILA = Json { ignoreUnknownKeys = true; encodeDefaults = false }

private fun vacioANulo(v: JsonElement): JsonElement = if (v is JsonPrimitive && v.isString && v.content.isEmpty()) JsonNull else v

/** Dominio → fila para insertar. */
internal fun <T> aFila(serializador: KSerializer<T>, datos: T): JsonObject {
    val obj = JSON_FILA.encodeToJsonElement(serializador, datos) as JsonObject
    return JsonObject(obj.mapValues { vacioANulo(it.value) })
}

/** Cambios parciales → fila para actualizar (una clave presente con null o `""` borra el valor). */
internal fun aFilaCambios(cambios: Cambios<*>): JsonObject = JsonObject(cambios.campos.mapValues { vacioANulo(it.value) })

/** Fila → dominio. Los `null` se descartan (aplican los valores por defecto de la entidad). */
internal fun <T> deFila(serializador: KSerializer<T>, fila: JsonObject): T = JSON_FILA.decodeFromJsonElement(serializador, limpiarFila(fila))

internal fun limpiarFila(fila: JsonObject): JsonObject {
    val out = LinkedHashMap<String, JsonElement>()
    for ((k, v) in fila) {
        if (v is JsonNull) continue
        out[k] = when {
            k == "hora" && v is JsonPrimitive && v.isString -> JsonPrimitive(v.content.take(5))
            (k == "monto_petitorio" || k == "monto_sentenciado") && v is JsonPrimitive && v.isString ->
                v.content.toDoubleOrNull()?.let { JsonPrimitive(it) } ?: v
            else -> v
        }
    }
    return JsonObject(out)
}

internal fun filasDe(texto: String): List<JsonObject> = when (val e = JSON_FILA.parseToJsonElement(texto)) {
    is JsonArray -> e.map { it as JsonObject }
    is JsonObject -> listOf(e)
    else -> emptyList()
}

internal fun JsonObject.texto(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
internal fun JsonObject.numero(k: String): Double? = (this[k] as? JsonPrimitive)?.doubleOrNull

/** Clave snake_case → camelCase (para el cuerpo que espera la Edge Function). */
internal fun aCamel(k: String): String = Regex("_([a-z])").replace(k) { it.groupValues[1].uppercase() }
