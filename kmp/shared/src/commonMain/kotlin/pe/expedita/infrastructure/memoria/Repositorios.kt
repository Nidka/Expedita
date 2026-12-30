package pe.expedita.infrastructure.memoria

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pe.expedita.application.*
import pe.expedita.domain.*
import pe.expedita.domain.avance.AvanceCliente
import pe.expedita.domain.avance.EnlaceCliente
import pe.expedita.domain.avance.construirAvance
import pe.expedita.domain.avance.enlaceVigente
import pe.expedita.domain.avance.generarToken
import pe.expedita.domain.cej.MovimientoLeido
import pe.expedita.domain.escritos.ModeloEscrito
import pe.expedita.domain.plazos.FERIADOS_NACIONALES
import pe.expedita.domain.plazos.Feriado
import pe.expedita.domain.shared.hoyEnLima
import pe.expedita.infrastructure.AlmacenLocal
import pe.expedita.infrastructure.word.GeneradorWordDocx
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Adaptadores en memoria (con copia opcional en un [AlmacenLocal]) para el modo demo y las pruebas.
 * Implementan los mismos puertos que Supabase: la interfaz no nota la diferencia.
 * Las actualizaciones parciales se aplican fusionando el JSON de la fila con los [Cambios].
 */

const val ORG_DEMO = "org-demo"

private val JSON = Json { encodeDefaults = true; ignoreUnknownKeys = true }

@OptIn(ExperimentalUuidApi::class)
private fun uuidAleatorio(): String = Uuid.random().toString()

val CONFIG_DEMO = ConfigOrg(
    orgId = ORG_DEMO,
    diasSinMovimiento = 30,
    driveUrl = "demo",
    driveToken = "demo",
    gmailUrl = "demo",
    gmailToken = "demo",
    membreteTitulo = "Estudio de demostración",
    membreteDetalle = "Av. Ejemplo 123, Lima · (01) 555-0000 · contacto@estudio.pe",
    ciudad = "Lima",
)

val MIEMBRO_DEMO = Miembro("m1", "u1", ORG_DEMO, "Usuario demo", "demo@expedita.pe", null, Rol.ADMIN)

/**
 * @property almacen dónde guardar los datos (null = solo memoria).
 * @property prefijo prefijo de las claves en el almacén.
 * @property ahora marca de tiempo ISO para `creadoEn`/`actualizadoEn`.
 * @property nuevoId generador de ids (en pruebas, secuencial).
 */
class OpcionesMemoria(
    val almacen: AlmacenLocal? = null,
    val prefijo: String = "expedita-demo",
    val reloj: Reloj = object : Reloj {
        override fun hoy(): LocalDate = hoyEnLima()
    },
    val ahora: () -> String = { Clock.System.now().toString() },
    val nuevoId: () -> String = ::uuidAleatorio,
    val config: ConfigOrg = CONFIG_DEMO,
)

/** Emite el nombre de la tabla cada vez que se escribe en ella. */
internal class Bus {
    val cambios = MutableSharedFlow<String>(extraBufferCapacity = 256)
    fun emitir(tabla: String) {
        cambios.tryEmit(tabla)
    }
}

internal class Almacen(private val o: OpcionesMemoria, val bus: Bus) {
    val ahora get() = o.ahora()
    fun uid() = o.nuevoId()

    fun <T> leer(tabla: String, serializador: KSerializer<T>, inicial: List<T>): MutableList<T> {
        val a = o.almacen ?: return inicial.toMutableList()
        return try {
            a.leer("${o.prefijo}:$tabla")?.let { JSON.decodeFromString(ListSerializer(serializador), it).toMutableList() }
                ?: inicial.toMutableList()
        } catch (_: Exception) {
            inicial.toMutableList()
        }
    }

    fun <T> escribir(tabla: String, serializador: KSerializer<T>, filas: List<T>) {
        o.almacen?.let {
            try {
                it.escribir("${o.prefijo}:$tabla", JSON.encodeToString(ListSerializer(serializador), filas))
            } catch (_: Exception) {
                /* cuota llena o navegación privada: seguimos en memoria */
            }
        }
        bus.emitir(tabla)
    }
}

internal fun <T> fusionar(serializador: KSerializer<T>, fila: T, campos: Map<String, JsonElement>, ahora: String? = null): T {
    val obj = JSON.encodeToJsonElement(serializador, fila) as JsonObject
    val mezcla = LinkedHashMap(obj)
    mezcla.putAll(campos)
    if (ahora != null && "actualizado_en" in mezcla) mezcla["actualizado_en"] = JsonPrimitive(ahora)
    return JSON.decodeFromJsonElement(serializador, JsonObject(mezcla))
}

internal open class RepoMemoria<T : Any>(
    protected val tabla: String,
    protected val almacen: Almacen,
    protected val serializador: KSerializer<T>,
    private val idDe: (T) -> Id,
    private val conMeta: (T, Id, String, String) -> T,
    inicial: List<T> = emptyList(),
) : Repositorio<T> {
    protected var filas: MutableList<T> = almacen.leer(tabla, serializador, inicial)

    protected fun guardar() = almacen.escribir(tabla, serializador, filas)

    override suspend fun listar(): List<T> = filas.toList()
    override suspend fun obtener(id: Id): T? = filas.firstOrNull { idDe(it) == id }

    override suspend fun crear(datos: T): T {
        val fila = conMeta(datos, almacen.uid(), ORG_DEMO, almacen.ahora)
        filas.add(fila)
        guardar()
        return fila
    }

    override suspend fun crearVarios(datos: List<T>): List<T> {
        val out = datos.map { conMeta(it, almacen.uid(), ORG_DEMO, almacen.ahora) }
        filas.addAll(out)
        guardar()
        return out
    }

    override suspend fun actualizar(id: Id, cambios: Cambios<T>): T {
        val i = filas.indexOfFirst { idDe(it) == id }
        if (i < 0) throw ErrorDeNegocio("Registro no encontrado.")
        filas[i] = fusionar(serializador, filas[i], cambios.campos, almacen.ahora)
        guardar()
        return filas[i]
    }

    override suspend fun eliminar(id: Id) {
        filas = filas.filter { idDe(it) != id }.toMutableList()
        guardar()
    }
}

internal class ExpedientesMemoria(almacen: Almacen) : RepoMemoria<Expediente>(
    "expedientes", almacen, Expediente.serializer(), { it.id },
    { e, id, org, ahora -> e.copy(id = id, orgId = org, creadoEn = ahora, actualizadoEn = ahora) },
), ExpedienteRepo {
    override suspend fun crear(datos: Expediente): Expediente {
        if (filas.any { it.numero == datos.numero }) throw ErrorDeNegocio("Ya existe un expediente con ese número.")
        return super.crear(datos)
    }

    override suspend fun crearVarios(datos: List<Expediente>): List<Expediente> {
        val vistos = filas.map { it.numero }.toMutableSet()
        for (d in datos) if (!vistos.add(d.numero)) throw ErrorDeNegocio("Ya existe un expediente con ese número.")
        return super.crearVarios(datos)
    }

    override suspend fun porNumero(numero: String): Expediente? = filas.firstOrNull { it.numero == numero }
}

internal class AccionesMemoria(almacen: Almacen) : RepoMemoria<Accion>(
    "acciones", almacen, Accion.serializer(), { it.id },
    { a, id, org, ahora -> a.copy(id = id, orgId = org, creadoEn = ahora) },
), AccionRepo {
    override suspend fun cumplirProximasAbiertas(expedienteId: Id, excepto: Id?) {
        for (i in filas.indices) {
            val a = filas[i]
            if (a.expedienteId == expedienteId && a.id != excepto && a.proximaFecha != null && !a.proximaCumplida) {
                filas[i] = a.copy(proximaCumplida = true)
            }
        }
        guardar()
    }
}

internal class VisitasMemoria(private val a: Almacen) : RepoMemoria<Visita>(
    "visitas", a, Visita.serializer(), { it.id },
    { v, id, org, ahora -> v.copy(id = id, orgId = org, creadoEn = ahora) },
), VisitaRepo {
    override suspend fun listarConItems(): List<Visita> = filas.toList()

    override suspend fun crearConItems(visita: Visita, items: List<NuevoVisitaItem>): Visita {
        val id = a.uid()
        val v = visita.copy(
            id = id,
            orgId = ORG_DEMO,
            creadoEn = a.ahora,
            items = items.map { VisitaItem(a.uid(), id, it.expedienteId, it.motivo, it.resultado, it.hecho, it.accionId) },
        )
        filas.add(v)
        guardar()
        return v
    }

    override suspend fun actualizarItem(id: Id, cambios: Cambios<VisitaItem>) {
        for (i in filas.indices) {
            val v = filas[i]
            if (v.items.any { it.id == id }) {
                filas[i] = v.copy(items = v.items.map { if (it.id == id) fusionar(VisitaItem.serializer(), it, cambios.campos) else it })
            }
        }
        guardar()
    }
}

private class MovimientosCejMemoria(private val almacen: Almacen) : MovimientosCejRepo {
    private val filas = almacen.leer("movimientos_cej", MovimientoCej.serializer(), emptyList())
    override suspend fun delExpediente(expedienteId: Id): List<MovimientoCej> = filas.filter { it.expedienteId == expedienteId }
    override suspend fun guardar(expedienteId: Id, movimientos: List<MovimientoLeido>): List<MovimientoCej> {
        val conocidas = delExpediente(expedienteId).mapTo(HashSet()) { it.huella }
        val nuevas = movimientos.filter { conocidas.add(it.huella) }.map {
            MovimientoCej(almacen.uid(), ORG_DEMO, expedienteId, it.huella, it.tipo, it.fecha, it.acto, it.resolucion, it.sumilla, almacen.ahora)
        }
        filas.addAll(nuevas)
        almacen.escribir("movimientos_cej", MovimientoCej.serializer(), filas)
        return nuevas
    }
}

private class JuzgadosMemoria(private val almacen: Almacen) : JuzgadoRepo {
    private val filas = almacen.leer("juzgados", Juzgado.serializer(), emptyList())
    override suspend fun listar(): List<Juzgado> = filas.toList()
    override suspend fun guardarSede(clave: String, nombre: String, sede: String) {
        val i = filas.indexOfFirst { it.clave == clave }
        val s = sede.trim().ifEmpty { null }
        if (i >= 0) filas[i] = filas[i].copy(sede = s) else filas.add(Juzgado(clave, ORG_DEMO, nombre, s))
        almacen.escribir("juzgados", Juzgado.serializer(), filas)
    }
}

private class ConfigMemoria(private val almacen: Almacen, inicial: ConfigOrg) : ConfigRepo {
    private var cfg: ConfigOrg = almacen.leer("config", ConfigOrg.serializer(), listOf(inicial)).first()
    override suspend fun obtener(): ConfigOrg = cfg
    override suspend fun guardar(cambios: Cambios<ConfigOrg>): ConfigOrg {
        cfg = fusionar(ConfigOrg.serializer(), cfg, cambios.campos)
        almacen.escribir("config", ConfigOrg.serializer(), listOf(cfg))
        return cfg
    }

    override suspend fun feriados(): List<Feriado> = FERIADOS_NACIONALES
    override suspend fun datosIntegracion() = DatosIntegracion("https://demo.supabase.co", "demo", "demo")
    override suspend fun ultimaRevisionSinoe(): String? = null
}

private class EquipoMemoria(private val a: Almacen) : EquipoRepo {
    private var invs = mutableListOf<Invitacion>()
    override suspend fun miembros(): List<Miembro> = listOf(MIEMBRO_DEMO)
    override suspend fun invitaciones(): List<Invitacion> = invs.toList()
    override suspend fun invitar(datos: Invitacion) {
        invs.add(datos.copy(id = a.uid()))
    }

    override suspend fun quitarInvitacion(id: Id) {
        invs = invs.filter { it.id != id }.toMutableList()
    }

    override suspend fun cambiarRol(miembroId: Id, rol: Rol) {}
    override suspend fun quitarMiembro(miembroId: Id) {}
}

internal class AuthDemo : AuthPort {
    override suspend fun sesionActual() = Sesion(MIEMBRO_DEMO, "Estudio de demostración")
    override suspend fun iniciarSesion(email: String, password: String) {}
    override suspend fun enviarEnlaceMagico(email: String) {}
    override suspend fun cerrarSesion() {}
    override fun alCambiar(): Flow<Unit> = emptyFlow()
    override suspend fun usuarioSinEstudio(): UsuarioSinEstudio? = null
    override suspend fun registrar(email: String, password: String) = true
    override suspend fun cambiarClave(nueva: String) {}
    override suspend fun recuperarClave(email: String) {}
    override suspend fun crearEstudio(nombreEstudio: String, nombreUsuario: String) {}
}

private class IADemo : AsistenteIA {
    private fun falla(): Nothing =
        throw ErrorDeNegocio("El asistente de IA se activa al conectar Supabase y la clave de Claude (modo demo).")

    override suspend fun analizarNotificacion(texto: String, actos: List<ActoRef>): AnalisisNotificacion = falla()
    override suspend fun analizarResolucion(pdfBase64: String, actos: List<ActoRef>): AnalisisNotificacion = falla()
    override suspend fun sugerirImpulsos(expedientes: List<ResumenExpedienteIA>): String = falla()
    override suspend fun redactarEscrito(datos: PeticionEscrito): String = falla()
    override suspend fun interpretarMensajes(mensajes: List<MensajeParaIA>, expedientes: List<ExpedienteRefIA>): List<AccionPropuestaIA> = falla()
}

private class EnlacesMemoria(private val almacen: Almacen, private val c: () -> Contenedor) : EnlacesClienteRepo {
    private var filas = almacen.leer("enlaces", EnlaceCliente.serializer(), emptyList())
    private fun guardar() = almacen.escribir("enlaces", EnlaceCliente.serializer(), filas)

    override suspend fun delExpediente(expedienteId: Id): List<EnlaceCliente> =
        filas.filter { it.expedienteId == expedienteId }.sortedByDescending { it.creadoEn }

    override suspend fun crear(expedienteId: Id, expira: LocalDate?): EnlaceCliente {
        val e = EnlaceCliente(almacen.uid(), expedienteId, generarToken(), expira, false, almacen.ahora)
        filas.add(e)
        guardar()
        return e
    }

    override suspend fun revocar(id: Id) {
        filas = filas.map { if (it.id == id) it.copy(revocado = true) else it }.toMutableList()
        guardar()
    }

    override suspend fun avance(token: String): AvanceCliente {
        val c = c()
        val hoy = c.reloj.hoy()
        val e = filas.firstOrNull { it.token == token }
        val exp = if (e != null && enlaceVigente(e, hoy)) c.expedientes.obtener(e.expedienteId) else null
        if (e == null || exp == null) throw ErrorDeNegocio("Enlace no válido o vencido")
        val acciones = c.acciones.listar()
        val audiencias = c.audiencias.listar()
        val sesion = c.auth.sesionActual()
        return construirAvance(sesion?.orgNombre ?: "Estudio", exp, acciones, audiencias, hoy, e.expira)
    }
}

/**
 * Contenedor completo en memoria. Excel queda sin lector (se sustituye en la composición) y Word usa el
 * generador de .docx real.
 */
fun contenedorMemoria(opciones: OpcionesMemoria = OpcionesMemoria()): Contenedor {
    val bus = Bus()
    val almacen = Almacen(opciones, bus)
    lateinit var c: Contenedor
    c = Contenedor(
        auth = AuthDemo(),
        expedientes = ExpedientesMemoria(almacen),
        acciones = AccionesMemoria(almacen),
        notificaciones = RepoMemoria(
            "notificaciones", almacen, Notificacion.serializer(), { it.id },
            { n, id, org, ahora -> n.copy(id = id, orgId = org, creadoEn = ahora) },
        ),
        audiencias = RepoMemoria(
            "audiencias", almacen, Audiencia.serializer(), { it.id },
            { a, id, org, ahora -> a.copy(id = id, orgId = org, creadoEn = ahora) },
        ),
        movimientosCej = MovimientosCejMemoria(almacen),
        visitas = VisitasMemoria(almacen),
        juzgados = JuzgadosMemoria(almacen),
        config = ConfigMemoria(almacen, opciones.config),
        equipo = EquipoMemoria(almacen),
        enlaces = EnlacesMemoria(almacen) { c },
        modelos = RepoMemoria(
            "modelos", almacen, ModeloEscrito.serializer(), { it.id },
            { m, id, org, ahora -> m.copy(id = id, orgId = org, creadoEn = ahora, actualizadoEn = ahora) },
        ),
        word = GeneradorWordDocx,
        auditoria = object : AuditoriaRepo {
            override suspend fun recientes(limite: Int): List<RegistroAuditoria> = emptyList()
        },
        cambios = object : CanalCambios {
            override fun suscribir(tablas: List<String>): Flow<String> = bus.cambios.filter { it in tablas }
        },
        ia = IADemo(),
        excel = object : LectorExcel {
            override suspend fun leerHoja(archivo: ByteArray, hoja: String): List<Map<String, Any?>> =
                throw ErrorDeNegocio("Lector de Excel no disponible en pruebas.")

            override suspend fun hojas(archivo: ByteArray): List<String> = emptyList()
        },
        drive = DriveDemo,
        gmail = GmailDemo,
        reloj = opciones.reloj,
    )
    return c
}
