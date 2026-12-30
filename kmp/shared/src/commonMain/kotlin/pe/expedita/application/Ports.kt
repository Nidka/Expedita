package pe.expedita.application

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import pe.expedita.domain.Accion
import pe.expedita.domain.Audiencia
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.Expediente
import pe.expedita.domain.FilaJson
import pe.expedita.domain.Id
import pe.expedita.domain.Juzgado
import pe.expedita.domain.Miembro
import pe.expedita.domain.MovimientoCej
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OperacionAuditada
import pe.expedita.domain.Rol
import pe.expedita.domain.Visita
import pe.expedita.domain.VisitaItem
import pe.expedita.domain.avance.AvanceCliente
import pe.expedita.domain.avance.EnlaceCliente
import pe.expedita.domain.cej.MovimientoLeido
import pe.expedita.domain.documentos.CatalogoDrive
import pe.expedita.domain.escritos.ModeloEscrito
import pe.expedita.domain.plazos.Feriado

/**
 * Puertos de la arquitectura hexagonal.
 * La aplicación solo conoce estas interfaces; los adaptadores (Supabase, Claude,
 * memoria para pruebas) viven en `pe.expedita.infrastructure` y se inyectan al arrancar.
 */

/**
 * Cambios parciales sobre una fila (equivale a `Partial<Nuevo<T>>` del TS).
 *
 * Solo las claves presentes se envían: un valor `null` borra la columna, y una clave ausente no la toca
 * (en Supabase un campo presente con `undefined` se borra; por eso esta distinción importa).
 * Las claves son los nombres de columna (snake_case), los mismos de `@SerialName` en las entidades.
 */
class Cambios<T> {
    private val _campos = LinkedHashMap<String, JsonElement>()

    /** Columna → nuevo valor JSON ([JsonNull] = borrar). Conserva el orden en que se fijaron. */
    val campos: Map<String, JsonElement> get() = _campos

    fun estaVacio(): Boolean = _campos.isEmpty()

    fun fijar(columna: String, valor: JsonElement): Cambios<T> = apply { _campos[columna] = valor }
    fun fijar(columna: String, valor: String?): Cambios<T> = fijar(columna, if (valor == null) JsonNull else JsonPrimitive(valor))
    fun fijar(columna: String, valor: Boolean?): Cambios<T> = fijar(columna, if (valor == null) JsonNull else JsonPrimitive(valor))
    fun fijar(columna: String, valor: Int?): Cambios<T> = fijar(columna, if (valor == null) JsonNull else JsonPrimitive(valor))
    fun fijar(columna: String, valor: Double?): Cambios<T> = fijar(columna, if (valor == null) JsonNull else JsonPrimitive(valor))
    fun fijar(columna: String, valor: LocalDate?): Cambios<T> =
        fijar(columna, if (valor == null) JsonNull else JsonPrimitive(valor.toString()))

    companion object {
        fun <T> de(vararg pares: Pair<String, JsonElement>): Cambios<T> = Cambios<T>().also { c -> pares.forEach { (k, v) -> c.fijar(k, v) } }
    }
}

/**
 * Repositorio genérico de una colección de la organización actual.
 * Para crear, se pasa una entidad «nueva»: `id`, `orgId`, `creadoEn` y `actualizadoEn` se ignoran
 * (los asigna el repositorio), igual que `Nuevo<T>` en el TS.
 */
interface Repositorio<T : Any> {
    suspend fun listar(): List<T>
    suspend fun obtener(id: Id): T?
    suspend fun crear(datos: T): T
    suspend fun crearVarios(datos: List<T>): List<T>
    suspend fun actualizar(id: Id, cambios: Cambios<T>): T
    suspend fun eliminar(id: Id)
}

interface ExpedienteRepo : Repositorio<Expediente> {
    suspend fun porNumero(numero: String): Expediente?
}

interface AccionRepo : Repositorio<Accion> {
    /** Marca como cumplidas las próximas acciones abiertas del expediente, salvo `excepto`. */
    suspend fun cumplirProximasAbiertas(expedienteId: Id, excepto: Id? = null)
}

typealias NotificacionRepo = Repositorio<Notificacion>
typealias AudienciaRepo = Repositorio<Audiencia>

/** Actuaciones ya leídas del CEJ, para detectar las nuevas. */
interface MovimientosCejRepo {
    suspend fun delExpediente(expedienteId: Id): List<MovimientoCej>

    /** Guarda las que falten (por huella) y devuelve solo las que se agregaron. */
    suspend fun guardar(expedienteId: Id, movimientos: List<MovimientoLeido>): List<MovimientoCej>
}

/** Un expediente por visitar, sin id (lo asigna el repositorio). Equivale a `Omit<VisitaItem, 'id' | 'visitaId'>`. */
data class NuevoVisitaItem(
    val expedienteId: Id,
    val motivo: String,
    val resultado: String? = null,
    val hecho: Boolean,
    val accionId: Id? = null,
)

interface VisitaRepo : Repositorio<Visita> {
    suspend fun listarConItems(): List<Visita>
    suspend fun crearConItems(visita: Visita, items: List<NuevoVisitaItem>): Visita
    suspend fun actualizarItem(id: Id, cambios: Cambios<VisitaItem>)
}

interface JuzgadoRepo {
    suspend fun listar(): List<Juzgado>
    suspend fun guardarSede(clave: String, nombre: String, sede: String)
}

data class DatosIntegracion(val supabaseUrl: String, val clavePublica: String, val claveEstudio: String)

interface ConfigRepo {
    suspend fun obtener(): ConfigOrg
    suspend fun guardar(cambios: Cambios<ConfigOrg>): ConfigOrg
    suspend fun feriados(): List<Feriado>

    /** Datos para conectar scripts externos (recordatorio). Solo administradores. */
    suspend fun datosIntegracion(): DatosIntegracion

    /** Última vez que el script de Google revisó el correo del SINOE (ISO 8601) */
    suspend fun ultimaRevisionSinoe(): String?
}

data class Invitacion(
    val id: Id = "",
    val email: String,
    val nombre: String,
    val rol: Rol,
)

/** Miembros e invitaciones del estudio (solo administradores escriben). */
interface EquipoRepo {
    suspend fun miembros(): List<Miembro>
    suspend fun invitaciones(): List<Invitacion>
    suspend fun invitar(datos: Invitacion)
    suspend fun quitarInvitacion(id: Id)
    suspend fun cambiarRol(miembroId: Id, rol: Rol)

    /** Quita a una persona del estudio (su cuenta sigue existiendo, pero ya no ve nada). */
    suspend fun quitarMiembro(miembroId: Id)
}

data class RegistroAuditoria(
    val id: Long,
    val tabla: String,
    val filaId: String,
    val operacion: OperacionAuditada,
    val usuario: Id? = null,
    val antes: FilaJson? = null,
    val despues: FilaJson? = null,
    val en: String,
)

/** Historial de cambios del estudio (solo administradores). */
interface AuditoriaRepo {
    suspend fun recientes(limite: Int): List<RegistroAuditoria>
}

/**
 * Cambios en vivo hechos por otros usuarios (RNF-09).
 * El flujo emite el nombre de la tabla que cambió; cancelar la recolección equivale a cancelar la suscripción.
 */
interface CanalCambios {
    fun suscribir(tablas: List<String>): Flow<String>
}

data class Sesion(val miembro: Miembro, val orgNombre: String)

interface AuthPort {
    suspend fun sesionActual(): Sesion?
    suspend fun iniciarSesion(email: String, password: String)
    suspend fun enviarEnlaceMagico(email: String)
    suspend fun cerrarSesion()

    /** Emite cada vez que cambia el estado de autenticación. */
    fun alCambiar(): Flow<Unit>

    /** Usuario autenticado que todavía no pertenece a ningún estudio (primer ingreso). */
    suspend fun usuarioSinEstudio(): UsuarioSinEstudio?

    /** Crea la cuenta con contraseña (sin correo). Devuelve false si Supabase aún exige confirmar el correo. */
    suspend fun registrar(email: String, password: String): Boolean

    /** Define o cambia la contraseña del usuario actual (para no depender del enlace por correo). */
    suspend fun cambiarClave(nueva: String)

    /** Envía un correo para crear una contraseña nueva (abre «Mi cuenta» al volver). */
    suspend fun recuperarClave(email: String)

    /** Crea el estudio y deja al usuario actual como administrador. */
    suspend fun crearEstudio(nombreEstudio: String, nombreUsuario: String)
}

data class UsuarioSinEstudio(val email: String)

/** Enlaces de avance para clientes (RF-40). `avance` es público: funciona sin sesión, solo con el token. */
interface EnlacesClienteRepo {
    suspend fun delExpediente(expedienteId: Id): List<EnlaceCliente>
    suspend fun crear(expedienteId: Id, expira: LocalDate? = null): EnlaceCliente
    suspend fun revocar(id: Id)
    suspend fun avance(token: String): AvanceCliente
}

/** Membrete del estudio para los escritos en Word (RF-36). */
data class Membrete(
    val titulo: String? = null,
    /** Dirección, teléfono, correo… una línea por renglón */
    val detalle: String? = null,
)

interface GeneradorWord {
    /** Devuelve el contenido del archivo .docx. */
    fun generar(texto: String, membrete: Membrete, titulo: String? = null): ByteArray
}

/** Biblioteca de modelos de escritos y jurisprudencia del estudio (RF-37). */
typealias ModeloRepo = Repositorio<ModeloEscrito>

// ---------- Asistente de IA ----------

data class AnalisisNotificacion(
    val numero: String? = null,
    val asunto: String? = null,
    val recibido: LocalDate? = null,
    /** id de acto del catálogo */
    val actoId: String? = null,
    /** Fecha fijada por la propia resolución, si la hay */
    val plazoFijado: LocalDate? = null,
    val resumen: String? = null,
)

data class ResumenExpedienteIA(
    val id: Id,
    val etiqueta: String,
    val via: String,
    val etapa: String? = null,
    val diasSinMovimiento: Int? = null,
    val proximoPlazo: String? = null,
    val alertas: List<String>,
    val ultimasAcciones: List<String>,
)

data class AccionPropuestaIA(
    val mensajeId: String,
    val telefono: String,
    val numero: String? = null,
    val tipo: String? = null,
    val descripcion: String? = null,
    val cargo: String? = null,
    val fecha: LocalDate? = null,
    val proxima: String? = null,
    val proximaFecha: LocalDate? = null,
    val proximaDiasHabiles: Int? = null,
    val duda: String? = null,
)

/** Acto del catálogo tal como se le muestra al asistente. */
data class ActoRef(val id: String, val nombre: String)

data class MensajeParaIA(val id: String, val telefono: String, val texto: String, val fecha: String)

data class ExpedienteRefIA(val numero: String, val codigo: String? = null, val cliente: String? = null)

data class PeticionEscrito(val expediente: Expediente, val tipo: String, val indicaciones: String)

interface AsistenteIA {
    suspend fun analizarNotificacion(texto: String, actos: List<ActoRef>): AnalisisNotificacion

    /** RF-35: lee el PDF de una resolución (base64) y propone acto, plazo y resumen */
    suspend fun analizarResolucion(pdfBase64: String, actos: List<ActoRef>): AnalisisNotificacion
    suspend fun sugerirImpulsos(expedientes: List<ResumenExpedienteIA>): String
    suspend fun redactarEscrito(datos: PeticionEscrito): String
    suspend fun interpretarMensajes(mensajes: List<MensajeParaIA>, expedientes: List<ExpedienteRefIA>): List<AccionPropuestaIA>
}

/** Lee una hoja de un archivo de Excel (su contenido en bytes) como filas con encabezado. */
interface LectorExcel {
    suspend fun leerHoja(archivo: ByteArray, hoja: String): List<Map<String, Any?>>

    /** Nombres de las hojas del libro, sin leer su contenido */
    suspend fun hojas(archivo: ByteArray): List<String>
}

/** Correo de aviso (SINOE) leído por el script de Gmail del estudio */
data class MensajeCorreo(
    val id: String,
    /** Fecha y hora ISO */
    val fecha: String,
    val de: String,
    val asunto: String,
    val texto: String,
)

interface GmailPort {
    suspend fun mensajes(url: String, clave: String): List<MensajeCorreo>
}

/** Catálogo del Drive del estudio (solo metadatos de carpetas y archivos). */
interface DrivePort {
    suspend fun catalogo(url: String, clave: String, fresco: Boolean = false): CatalogoDrive
}

interface Reloj {
    fun hoy(): LocalDate
}
