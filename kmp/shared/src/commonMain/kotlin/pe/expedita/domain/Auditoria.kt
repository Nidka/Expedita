package pe.expedita.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/** Traduce los registros técnicos de auditoría a frases que entiende el estudio. */

@Serializable
enum class OperacionAuditada {
    @SerialName("INSERT") INSERT,
    @SerialName("UPDATE") UPDATE,
    @SerialName("DELETE") DELETE,
}

/** Fila de base de datos: nombre de columna → valor JSON (una columna ausente es distinta de `null`). */
typealias FilaJson = Map<String, JsonElement>

data class CambioAuditado(
    val tabla: String,
    val operacion: OperacionAuditada,
    val antes: FilaJson? = null,
    val despues: FilaJson? = null,
)

private val ENTIDAD: Map<String, String> = mapOf(
    "expedientes" to "el expediente",
    "acciones" to "una acción",
    "notificaciones" to "una notificación",
    "audiencias" to "una audiencia",
    "visitas" to "una visita",
    "visita_items" to "un expediente de visita",
    "juzgados" to "la sede de un juzgado",
    "config_org" to "los ajustes de plazos",
    "miembros" to "un miembro del equipo",
)

private val CAMPO: Map<String, String> = mapOf(
    "etapa" to "etapa",
    "estado" to "estado",
    "materia" to "materia",
    "cliente" to "cliente",
    "codigo" to "código",
    "notas" to "notas",
    "via" to "vía",
    "organo" to "juzgado",
    "especialista" to "especialista",
    "descripcion" to "detalle",
    "fecha" to "fecha",
    "tipo" to "tipo",
    "responsable" to "responsable",
    "cargo" to "cargo",
    "proxima" to "próxima acción",
    "proxima_fecha" to "fecha límite",
    "proxima_cumplida" to "cumplimiento",
    "vencimiento" to "vencimiento",
    "atendida_en" to "atención",
    "hora" to "hora",
    "lugar" to "lugar",
    "modalidad" to "modalidad",
    "rol" to "rol",
    "dias_inhabiles" to "días inhábiles",
    "dias_sin_movimiento" to "umbral sin movimiento",
    "sede" to "sede",
    "resultado" to "resultado",
    "hecho" to "visitado",
    "actuacion_pendiente" to "actuación pendiente",
    "ultima_revision_cej" to "revisión del CEJ",
)

/** Campos que cambian solos y no aportan al historial */
private val IGNORADOS = setOf("actualizado_en", "creado_en")

fun camposCambiados(antes: FilaJson = emptyMap(), despues: FilaJson = emptyMap()): List<String> {
    val claves = LinkedHashSet<String>()
    claves.addAll(antes.keys)
    claves.addAll(despues.keys)
    // JSON.stringify(undefined) ≠ JSON.stringify(null): una clave ausente no equivale a un null explícito
    return claves.filter { it !in IGNORADOS && antes[it] != despues[it] }
}

/** Identificación corta del registro afectado, si se puede (p. ej. «LA-04» o el número del expediente). */
fun referencia(c: CambioAuditado): String? {
    val fila = c.despues ?: c.antes ?: emptyMap()
    // `a ?? b ?? c`: el primer valor que no sea ausente ni null (una cadena vacía sí cuenta)
    val v = listOf("codigo", "numero", "asunto", "tipo", "nombre", "juzgado")
        .firstNotNullOfOrNull { k -> fila[k]?.takeIf { it !is JsonNull } }
    return (v as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
}

fun describirCambio(c: CambioAuditado): String {
    val entidad = ENTIDAD[c.tabla] ?: c.tabla
    val ref = referencia(c)
    val sujeto = if (ref != null) "$entidad $ref" else entidad
    if (c.operacion == OperacionAuditada.INSERT) return "Creó $sujeto"
    if (c.operacion == OperacionAuditada.DELETE) return "Eliminó $sujeto"
    val campos = camposCambiados(c.antes ?: emptyMap(), c.despues ?: emptyMap()).map { CAMPO[it] ?: it.replace('_', ' ') }
    return if (campos.isNotEmpty()) "Editó $sujeto: ${campos.joinToString(", ")}" else "Editó $sujeto"
}
