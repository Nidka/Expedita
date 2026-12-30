package pe.expedita.infrastructure.supabase

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.postgrest.result.PostgrestResult
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pe.expedita.application.*
import pe.expedita.domain.*
import pe.expedita.domain.avance.AvanceCliente
import pe.expedita.domain.avance.EnlaceCliente
import pe.expedita.domain.avance.generarToken
import pe.expedita.domain.cej.MovimientoLeido
import pe.expedita.domain.escritos.ModeloEscrito
import pe.expedita.domain.plazos.FERIADOS_NACIONALES
import pe.expedita.domain.plazos.Feriado
import pe.expedita.domain.plazos.unirFeriados
import pe.expedita.domain.shared.parsearFechaISO
import kotlin.random.Random

/** Devuelve el id de la organización activa (lo fija el adaptador de auth). */
typealias OrgActual = () -> Id

private const val LOTE = 500
private const val PAGINA = 1000L

private fun PostgrestResult.filas(): List<JsonObject> = filasDe(data)

/** PostgREST limita a 1000 filas por consulta: pide páginas hasta la última. */
private suspend fun todasLasPaginas(pedir: suspend (desde: Long, hasta: Long) -> PostgrestResult): List<JsonObject> {
    val filas = ArrayList<JsonObject>()
    var desde = 0L
    while (true) {
        val lote = pedir(desde, desde + PAGINA - 1).filas()
        filas.addAll(lote)
        if (lote.size < PAGINA) return filas
        desde += PAGINA
    }
}

internal open class RepoSupabase<T : Any>(
    protected val sb: ClienteSupabase,
    protected val tabla: String,
    protected val org: OrgActual,
    protected val serializador: KSerializer<T>,
    private val columnaOrden: String = "creado_en",
    private val ascendente: Boolean = false,
) : Repositorio<T> {
    protected fun q() = sb.cliente.postgrest.from(tabla)
    protected fun dec(f: JsonObject): T = deFila(serializador, f)

    override suspend fun listar(): List<T> = consulta {
        todasLasPaginas { desde, hasta ->
            q().select(Columns.ALL) {
                filter { eq("org_id", org()) }
                order(columnaOrden, if (ascendente) Order.ASCENDING else Order.DESCENDING)
                // Desempate: sin él, filas con la misma fecha pueden repetirse o faltar entre páginas
                order("id", Order.ASCENDING)
                range(desde, hasta)
            }
        }.map(::dec)
    }

    override suspend fun obtener(id: Id): T? = consulta {
        q().select(Columns.ALL) {
            filter { eq("id", id) }
            limit(1)
        }.filas().firstOrNull()?.let(::dec)
    }

    override suspend fun crear(datos: T): T = consulta {
        val fila = JsonObject(aFila(serializador, datos) + ("org_id" to JsonPrimitive(org())))
        dec(q().insert(fila) { select() }.filas().first())
    }

    override suspend fun crearVarios(datos: List<T>): List<T> = consulta {
        val out = ArrayList<T>()
        for (lote in datos.chunked(LOTE)) {
            val o = org()
            val filas = lote.map { JsonObject(aFila(serializador, it) + ("org_id" to JsonPrimitive(o))) }
            out.addAll(q().insert(filas) { select() }.filas().map(::dec))
        }
        out
    }

    override suspend fun actualizar(id: Id, cambios: Cambios<T>): T = consulta {
        val r = q().update(aFilaCambios(cambios)) {
            select()
            filter { eq("id", id) }
        }.filas().firstOrNull() ?: throw ErrorDeNegocio("Registro no encontrado.")
        dec(r)
    }

    override suspend fun eliminar(id: Id) = consulta {
        q().delete { filter { eq("id", id) } }
        Unit
    }
}

internal class ExpedientesSupabase(sb: ClienteSupabase, org: OrgActual) :
    RepoSupabase<Expediente>(sb, "expedientes", org, Expediente.serializer(), "codigo", true), ExpedienteRepo {
    override suspend fun porNumero(numero: String): Expediente? = consulta {
        q().select(Columns.ALL) {
            filter {
                eq("org_id", org())
                eq("numero", numero)
            }
            limit(1)
        }.filas().firstOrNull()?.let(::dec)
    }
}

internal class AccionesSupabase(sb: ClienteSupabase, org: OrgActual) :
    RepoSupabase<Accion>(sb, "acciones", org, Accion.serializer(), "fecha", false), AccionRepo {
    override suspend fun cumplirProximasAbiertas(expedienteId: Id, excepto: Id?) = consulta {
        q().update(buildJsonObject { put("proxima_cumplida", true) }) {
            filter {
                eq("expediente_id", expedienteId)
                eq("proxima_cumplida", false)
                filterNot("proxima_fecha", FilterOperator.IS, "null")
                if (excepto != null) neq("id", excepto)
            }
        }
        Unit
    }
}

internal fun notificacionesSupabase(sb: ClienteSupabase, org: OrgActual): NotificacionRepo =
    RepoSupabase(sb, "notificaciones", org, Notificacion.serializer(), "recibido", false)

internal fun modelosSupabase(sb: ClienteSupabase, org: OrgActual): ModeloRepo =
    RepoSupabase(sb, "modelos_escrito", org, ModeloEscrito.serializer(), "titulo", true)

internal fun audienciasSupabase(sb: ClienteSupabase, org: OrgActual): AudienciaRepo =
    RepoSupabase(sb, "audiencias", org, Audiencia.serializer(), "fecha", true)

internal class MovimientosCejSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : MovimientosCejRepo {
    override suspend fun delExpediente(expedienteId: Id): List<MovimientoCej> = consulta {
        todasLasPaginas { desde, hasta ->
            sb.cliente.postgrest.from("movimientos_cej").select(Columns.ALL) {
                filter { eq("expediente_id", expedienteId) }
                order("fecha", Order.DESCENDING)
                order("id", Order.ASCENDING)
                range(desde, hasta)
            }
        }.map { deFila(MovimientoCej.serializer(), it) }
    }

    override suspend fun guardar(expedienteId: Id, movimientos: List<MovimientoLeido>): List<MovimientoCej> = consulta {
        val o = org()
        // Todas las filas llevan las mismas columnas: PostgREST lo exige al insertar en lote
        val filas = movimientos.map { m ->
            buildJsonObject {
                put("org_id", o)
                put("expediente_id", expedienteId)
                put("huella", m.huella)
                put("tipo", m.tipo.valor)
                put("fecha", m.fecha.toString())
                put("acto", m.acto)
                put("resolucion", m.resolucion)
                put("sumilla", m.sumilla)
            }
        }
        sb.cliente.postgrest.from("movimientos_cej").upsert(filas) {
            onConflict = "org_id,expediente_id,huella"
            ignoreDuplicates = true
            select()
        }.filas().map { deFila(MovimientoCej.serializer(), it) }
    }
}

internal class VisitasSupabase(private val sb2: ClienteSupabase, org: OrgActual) :
    RepoSupabase<Visita>(sb2, "visitas", org, Visita.serializer(), "fecha", false), VisitaRepo {

    override suspend fun listarConItems(): List<Visita> = consulta {
        todasLasPaginas { desde, hasta ->
            q().select(Columns.raw("*, visita_items(*)")) {
                filter { eq("org_id", org()) }
                order("fecha", Order.DESCENDING)
                order("id", Order.ASCENDING)
                range(desde, hasta)
            }
        }.map { f ->
            val items = (f["visita_items"] as? JsonArray).orEmpty().map { deFila(VisitaItem.serializer(), it as JsonObject) }
            dec(JsonObject(f - "visita_items")).copy(items = items)
        }
    }

    override suspend fun crearConItems(visita: Visita, items: List<NuevoVisitaItem>): Visita = consulta {
        // Los items se guardan aparte: la fila de la visita no lleva la lista.
        val v = crear(visita.copy(items = emptyList()))
        val creados = if (items.isEmpty()) emptyList() else {
            val o = org()
            val filas = items.map { i ->
                val item = VisitaItem(expedienteId = i.expedienteId, motivo = i.motivo, resultado = i.resultado, hecho = i.hecho, accionId = i.accionId)
                val base = aFila(VisitaItem.serializer(), item).toMutableMap()
                base["visita_id"] = JsonPrimitive(v.id)
                base["org_id"] = JsonPrimitive(o)
                JsonObject(base)
            }
            sb2.cliente.postgrest.from("visita_items").insert(filas) { select() }.filas().map { deFila(VisitaItem.serializer(), it) }
        }
        v.copy(items = creados)
    }

    override suspend fun actualizarItem(id: Id, cambios: Cambios<VisitaItem>) = consulta {
        sb2.cliente.postgrest.from("visita_items").update(aFilaCambios(cambios)) { filter { eq("id", id) } }
        Unit
    }
}

internal class JuzgadosSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : JuzgadoRepo {
    override suspend fun listar(): List<Juzgado> = consulta {
        sb.cliente.postgrest.from("juzgados").select(Columns.ALL) { filter { eq("org_id", org()) } }
            .filas().map { deFila(Juzgado.serializer(), it) }
    }

    override suspend fun guardarSede(clave: String, nombre: String, sede: String) = consulta {
        sb.cliente.postgrest.from("juzgados").upsert(
            buildJsonObject {
                put("org_id", org())
                put("clave", clave)
                put("nombre", nombre)
                val s = sede.trim()
                if (s.isEmpty()) put("sede", JsonNull) else put("sede", s)
            },
        )
        Unit
    }
}

internal class ConfigSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : ConfigRepo {
    override suspend fun obtener(): ConfigOrg = consulta {
        val f = sb.cliente.postgrest.from("config_org").select(
            Columns.raw(
                "org_id, dias_sin_movimiento, dias_inhabiles, equipo_whatsapp, drive_url, drive_token, gmail_url, gmail_token, " +
                    "membrete_titulo, membrete_detalle, ciudad, token_calendario",
            ),
        ) {
            filter { eq("org_id", org()) }
            limit(1)
        }.filas().firstOrNull() ?: throw ErrorDeNegocio("No se encontró la configuración del estudio.")
        deFila(ConfigOrg.serializer(), f)
    }

    override suspend fun guardar(cambios: Cambios<ConfigOrg>): ConfigOrg {
        consulta {
            sb.cliente.postgrest.from("config_org").update(aFilaCambios(cambios)) { filter { eq("org_id", org()) } }
        }
        return obtener()
    }

    override suspend fun datosIntegracion(): DatosIntegracion = consulta {
        val r = sb.cliente.postgrest.rpc("token_integracion", buildJsonObject { put("p_org", org()) })
        val clave = (JSON_FILA.parseToJsonElement(r.data) as? JsonPrimitive)?.content ?: ""
        DatosIntegracion(sb.config.supabaseUrl.orEmpty(), sb.config.supabaseAnonKey.orEmpty(), clave)
    }

    override suspend fun ultimaRevisionSinoe(): String? = consulta {
        sb.cliente.postgrest.from("sinoe_revisiones").select(Columns.raw("revisado_en")) {
            filter { eq("org_id", org()) }
            limit(1)
        }.filas().firstOrNull()?.texto("revisado_en")
    }

    override suspend fun feriados(): List<Feriado> = consulta {
        // Los calculados cubren todos los años; la tabla suma los extraordinarios que declare el Gobierno
        val extra = sb.cliente.postgrest.from("feriados").select(Columns.raw("fecha, nombre")) { order("fecha", Order.ASCENDING) }
            .filas().mapNotNull { f ->
                val fecha = f.texto("fecha")?.let { parsearFechaISO(it) } ?: return@mapNotNull null
                Feriado(fecha, f.texto("nombre") ?: "")
            }
        unirFeriados(extra, FERIADOS_NACIONALES)
    }
}

/** Cambios de otros usuarios vía Supabase Realtime (RNF-09). Cancelar la recolección cierra el canal. */
internal class CambiosSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : CanalCambios {
    @OptIn(DelicateCoroutinesApi::class)
    override fun suscribir(tablas: List<String>): Flow<String> = callbackFlow {
        val realtime = sb.cliente.realtime
        val canal = sb.cliente.channel("org-${org()}-${Random.nextLong().toString(36)}")
        for (t in tablas) {
            val flujo = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = t
                filter("org_id", FilterOperator.EQ, org())
            }
            launch { flujo.collect { trySend(t) } }
        }
        canal.subscribe()
        awaitClose {
            GlobalScope.launch {
                try {
                    canal.unsubscribe()
                    realtime.removeChannel(canal)
                } catch (_: Exception) {
                    /* ya cerrado */
                }
            }
        }
    }
}

internal class EquipoSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : EquipoRepo {
    override suspend fun miembros(): List<Miembro> = consulta {
        sb.cliente.postgrest.from("miembros").select(Columns.ALL) {
            filter { eq("org_id", org()) }
            order("nombre", Order.ASCENDING)
        }.filas().map { deFila(Miembro.serializer(), it) }
    }

    override suspend fun invitaciones(): List<Invitacion> = consulta {
        sb.cliente.postgrest.from("invitaciones").select(Columns.raw("id, email, nombre, rol")) {
            filter { eq("org_id", org()) }
            order("creado_en", Order.ASCENDING)
        }.filas().map { f ->
            Invitacion(
                id = f.texto("id") ?: "",
                email = f.texto("email") ?: "",
                nombre = f.texto("nombre") ?: "",
                rol = Rol.deValor(f.texto("rol") ?: "") ?: Rol.ABOGADO,
            )
        }
    }

    override suspend fun invitar(datos: Invitacion) = consulta {
        sb.cliente.postgrest.from("invitaciones").upsert(
            value = buildJsonObject {
                put("org_id", org())
                put("email", datos.email.trim().lowercase())
                put("nombre", datos.nombre.trim())
                put("rol", datos.rol.valor)
            },
            { onConflict = "org_id,email" },
        )
        Unit
    }

    override suspend fun quitarInvitacion(id: Id) = consulta {
        sb.cliente.postgrest.from("invitaciones").delete { filter { eq("id", id) } }
        Unit
    }

    override suspend fun cambiarRol(miembroId: Id, rol: Rol) = consulta {
        sb.cliente.postgrest.from("miembros").update(buildJsonObject { put("rol", rol.valor) }) { filter { eq("id", miembroId) } }
        Unit
    }

    override suspend fun quitarMiembro(miembroId: Id) = consulta {
        sb.cliente.postgrest.from("miembros").delete { filter { eq("id", miembroId) } }
        Unit
    }
}

internal class AuditoriaSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : AuditoriaRepo {
    override suspend fun recientes(limite: Int): List<RegistroAuditoria> = consulta {
        sb.cliente.postgrest.from("auditoria").select(Columns.raw("id, tabla, fila_id, operacion, usuario, antes, despues, en")) {
            filter { eq("org_id", org()) }
            order("en", Order.DESCENDING)
            limit(limite.toLong())
        }.filas().mapNotNull { f ->
            val op = f.texto("operacion")?.let { o -> OperacionAuditada.entries.firstOrNull { it.name == o } } ?: return@mapNotNull null
            RegistroAuditoria(
                id = f.numero("id")?.toLong() ?: 0L,
                tabla = f.texto("tabla") ?: "",
                filaId = f.texto("fila_id") ?: "",
                operacion = op,
                usuario = f.texto("usuario"),
                antes = f["antes"] as? JsonObject,
                despues = f["despues"] as? JsonObject,
                en = f.texto("en") ?: "",
            )
        }
    }
}

internal class EnlacesClienteSupabase(private val sb: ClienteSupabase, private val org: OrgActual) : EnlacesClienteRepo {
    private val columnas = "id, expediente_id, token, expira, revocado, creado_en"

    override suspend fun delExpediente(expedienteId: Id): List<EnlaceCliente> = consulta {
        sb.cliente.postgrest.from("enlaces_cliente").select(Columns.raw(columnas)) {
            filter { eq("expediente_id", expedienteId) }
            order("creado_en", Order.DESCENDING)
        }.filas().map { deFila(EnlaceCliente.serializer(), it) }
    }

    override suspend fun crear(expedienteId: Id, expira: LocalDate?): EnlaceCliente = consulta {
        val fila = buildJsonObject {
            put("org_id", org())
            put("expediente_id", expedienteId)
            put("token", generarToken())
            if (expira == null) put("expira", JsonNull) else put("expira", expira.toString())
        }
        deFila(EnlaceCliente.serializer(), sb.cliente.postgrest.from("enlaces_cliente").insert(fila) { select(Columns.raw(columnas)) }.filas().first())
    }

    override suspend fun revocar(id: Id) = consulta {
        sb.cliente.postgrest.from("enlaces_cliente").update(buildJsonObject { put("revocado", true) }) { filter { eq("id", id) } }
        Unit
    }

    /** Público: funciona sin sesión, solo con el token. */
    override suspend fun avance(token: String): AvanceCliente = consulta {
        val r = sb.cliente.postgrest.rpc("avance_cliente", buildJsonObject { put("p_token", token) })
        val obj = filasDe(r.data).firstOrNull() ?: throw ErrorDeNegocio("Enlace no válido o vencido")
        deFila(AvanceCliente.serializer(), obj)
    }
}
