package pe.expedita.infrastructure.google

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import pe.expedita.application.DrivePort
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.application.GmailPort
import pe.expedita.application.MensajeCorreo
import pe.expedita.domain.documentos.ArchivoDrive
import pe.expedita.domain.documentos.CarpetaDrive
import pe.expedita.domain.documentos.CatalogoDrive

private fun JsonObject.s(k: String): String = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content ?: ""

private fun archivo(o: JsonObject) = ArchivoDrive(
    id = o.s("id"), nombre = o.s("nombre"), tipo = o.s("tipo"), url = o.s("url"), actualizado = o.s("actualizado"),
    tamano = (o["tamano"] as? JsonPrimitive)?.longOrNull,
)

private fun carpeta(o: JsonObject): CarpetaDrive = CarpetaDrive(
    id = o.s("id"), nombre = o.s("nombre"), url = o.s("url"), actualizado = o.s("actualizado"),
    archivos = (o["archivos"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::archivo) },
    subcarpetas = (o["subcarpetas"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::carpeta) },
)

/**
 * Consulta un script de Google (Apps Script publicado como aplicación web) del estudio.
 * El script valida la clave y responde JSON. Se usa para el Drive y para los avisos del SINOE en Gmail.
 */
class ClienteAppsScript(private val http: HttpClient = HttpClient()) {
    suspend fun consultar(url: String, parametros: Map<String, String>): JsonElement {
        val direccion = try {
            Url(url.trim())
        } catch (e: Exception) {
            throw ErrorDeNegocio("La dirección del script no es válida. Debe terminar en /exec.")
        }
        if (direccion.host != "script.google.com" || !direccion.encodedPath.endsWith("/exec")) {
            throw ErrorDeNegocio("La dirección debe ser la del script de Google y terminar en /exec.")
        }
        val respuesta = try {
            http.get(direccion) { parametros.forEach { (k, v) -> parameter(k, v) } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ErrorDeNegocio("No se pudo contactar al script de Google. Revisa que esté implementado como aplicación web con acceso para «Cualquier usuario».")
        }
        if (!respuesta.status.isSuccess()) throw ErrorDeNegocio("El script de Google respondió con error ${respuesta.status.value}.")
        val datos = try {
            Json.parseToJsonElement(respuesta.bodyAsText())
        } catch (e: Exception) {
            throw ErrorDeNegocio("El script no devolvió datos. ¿Se implementó la última versión como aplicación web?")
        }
        val error = (datos as? JsonObject)?.get("error")
        if (error is JsonPrimitive && error !is JsonNull && error.content.isNotEmpty() && error.content != "false") {
            throw ErrorDeNegocio(if (error.content == "No autorizado") "La clave no coincide con la del script." else error.content)
        }
        return datos
    }

    val drive: DrivePort = object : DrivePort {
        override suspend fun catalogo(url: String, clave: String, fresco: Boolean): CatalogoDrive {
            val o = consultar(url, if (fresco) mapOf("clave" to clave, "fresco" to "1") else mapOf("clave" to clave)) as? JsonObject
                ?: throw ErrorDeNegocio("El script no devolvió datos.")
            return CatalogoDrive(
                raiz = o.s("raiz"),
                generado = o.s("generado"),
                carpetas = (o["carpetas"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::carpeta) },
            )
        }
    }

    val gmail: GmailPort = object : GmailPort {
        override suspend fun mensajes(url: String, clave: String): List<MensajeCorreo> {
            val o = consultar(url, mapOf("clave" to clave)) as? JsonObject
            return (o?.get("mensajes") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map {
                MensajeCorreo(it.s("id"), it.s("fecha"), it.s("de"), it.s("asunto"), it.s("texto"))
            }
        }
    }
}
