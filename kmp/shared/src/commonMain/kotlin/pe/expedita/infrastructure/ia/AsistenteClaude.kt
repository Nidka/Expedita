package pe.expedita.infrastructure.ia

import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import pe.expedita.application.*
import pe.expedita.domain.Expediente
import pe.expedita.domain.TIPOS_ACCION
import pe.expedita.domain.shared.parsearFechaISO
import pe.expedita.infrastructure.supabase.ClienteSupabase
import pe.expedita.infrastructure.supabase.JSON_FILA
import pe.expedita.infrastructure.supabase.aCamel
import pe.expedita.infrastructure.supabase.texto

private fun JsonObjectBuilder.putOpc(k: String, v: String?) {
    if (v != null) put(k, v)
}

private fun JsonObject.fecha(k: String): LocalDate? = texto(k)?.let { parsearFechaISO(it.take(10)) }

private fun aAnalisis(r: JsonElement): AnalisisNotificacion {
    val o = r as? JsonObject ?: throw ErrorDeNegocio("El asistente devolvió una respuesta inesperada.")
    return AnalisisNotificacion(
        numero = o.texto("numero"),
        asunto = o.texto("asunto"),
        recibido = o.fecha("recibido"),
        actoId = o.texto("actoId"),
        plazoFijado = o.fecha("plazoFijado"),
        resumen = o.texto("resumen"),
    )
}

private fun actosJson(actos: List<ActoRef>) = buildJsonArray {
    for (a in actos) add(
        buildJsonObject {
            put("id", a.id)
            put("nombre", a.nombre)
        },
    )
}

/**
 * Adaptador de IA: llama a la Edge Function «asistente» de Supabase, que es la única que conoce la
 * clave de Claude. Esta aplicación nunca lleva ninguna clave de IA.
 */
internal class AsistenteClaude(private val sb: ClienteSupabase) : AsistenteIA {
    private suspend fun invocar(cuerpo: JsonObject): JsonElement {
        val respuesta = try {
            sb.cliente.functions.invoke("asistente", cuerpo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            var mensaje = "No se pudo contactar al asistente."
            try {
                val detalle = JSON_FILA.parseToJsonElement(e.response.bodyAsText()) as? JsonObject
                detalle?.texto("error")?.let { mensaje = it }
            } catch (_: Exception) {
                /* sin detalle */
            }
            throw ErrorDeNegocio(mensaje)
        } catch (e: Exception) {
            throw ErrorDeNegocio("No se pudo contactar al asistente.")
        }
        val datos = JSON_FILA.parseToJsonElement(respuesta.bodyAsText()) as? JsonObject
        return datos?.get("resultado") ?: throw ErrorDeNegocio("El asistente no devolvió resultado.")
    }

    override suspend fun analizarNotificacion(texto: String, actos: List<ActoRef>): AnalisisNotificacion =
        aAnalisis(
            invocar(
                buildJsonObject {
                    put("tipo", "analizar-notificacion")
                    put("texto", texto)
                    put("actos", actosJson(actos))
                },
            ),
        )

    override suspend fun analizarResolucion(pdfBase64: String, actos: List<ActoRef>): AnalisisNotificacion =
        aAnalisis(
            invocar(
                buildJsonObject {
                    put("tipo", "analizar-resolucion")
                    put("pdf", pdfBase64)
                    put("actos", actosJson(actos))
                },
            ),
        )

    override suspend fun sugerirImpulsos(expedientes: List<ResumenExpedienteIA>): String {
        val r = invocar(
            buildJsonObject {
                put("tipo", "sugerir-impulsos")
                put(
                    "expedientes",
                    buildJsonArray {
                        for (e in expedientes) add(
                            buildJsonObject {
                                put("id", e.id)
                                put("etiqueta", e.etiqueta)
                                put("via", e.via)
                                putOpc("etapa", e.etapa)
                                e.diasSinMovimiento?.let { put("diasSinMovimiento", it) }
                                putOpc("proximoPlazo", e.proximoPlazo)
                                put("alertas", JsonArray(e.alertas.map { JsonPrimitive(it) }))
                                put("ultimasAcciones", JsonArray(e.ultimasAcciones.map { JsonPrimitive(it) }))
                            },
                        )
                    },
                )
            },
        ) as? JsonObject
        return r?.texto("texto") ?: ""
    }

    override suspend fun redactarEscrito(datos: PeticionEscrito): String {
        // El expediente viaja en camelCase y sin los campos internos, igual que en la versión web.
        val interno = setOf("id", "org_id", "creado_en", "actualizado_en")
        val exp = JSON_FILA.encodeToJsonElement(Expediente.serializer(), datos.expediente) as JsonObject
        val limpio = JsonObject(exp.filterKeys { it !in interno }.mapKeys { aCamel(it.key) })
        val r = invocar(
            buildJsonObject {
                put("tipo", "redactar-escrito")
                put("expediente", limpio)
                put("tipoEscrito", datos.tipo)
                put("indicaciones", datos.indicaciones)
            },
        ) as? JsonObject
        return r?.texto("texto") ?: ""
    }

    override suspend fun interpretarMensajes(mensajes: List<MensajeParaIA>, expedientes: List<ExpedienteRefIA>): List<AccionPropuestaIA> {
        val items = invocar(
            buildJsonObject {
                put("tipo", "interpretar-mensajes")
                put(
                    "mensajes",
                    buildJsonArray {
                        for (m in mensajes) add(
                            buildJsonObject {
                                put("id", m.id)
                                put("telefono", m.telefono)
                                put("texto", m.texto)
                                put("fecha", m.fecha)
                            },
                        )
                    },
                )
                put(
                    "expedientes",
                    buildJsonArray {
                        for (e in expedientes) add(
                            buildJsonObject {
                                put("numero", e.numero)
                                putOpc("codigo", e.codigo)
                                putOpc("cliente", e.cliente)
                            },
                        )
                    },
                )
                put("tiposAccion", JsonArray(TIPOS_ACCION.map { JsonPrimitive(it.texto) }))
            },
        ) as? JsonArray ?: return emptyList()
        return items.mapNotNull { it as? JsonObject }.map { i ->
            AccionPropuestaIA(
                mensajeId = i.texto("mensajeId") ?: "",
                telefono = i.texto("telefono") ?: "",
                numero = i.texto("numero"),
                tipo = i.texto("tipo"),
                descripcion = i.texto("descripcion"),
                cargo = i.texto("cargo"),
                fecha = i.fecha("fecha"),
                proxima = i.texto("proxima"),
                proximaFecha = i.fecha("proximaFecha"),
                proximaDiasHabiles = (i["proximaDiasHabiles"] as? JsonPrimitive)?.intOrNull,
                duda = i.texto("duda"),
            )
        }
    }
}
