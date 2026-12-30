package pe.expedita.domain

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pe.expedita.domain.plazos.ViaId

/**
 * Entidades del dominio. Los nombres de campo serializados son las columnas de la base de datos
 * (snake_case), la misma conversión que hace `aSnake` en el adaptador TS de Supabase.
 *
 * Los campos `id`, `orgId`, `creadoEn` y `actualizadoEn` tienen valor por defecto vacío: una entidad
 * «nueva» (equivale a `Nuevo<T>` del TS) se construye sin ellos y, con `encodeDefaults = false`,
 * se omiten al insertar para que apliquen los valores por defecto de la base.
 * Las fechas de calendario son [LocalDate] (se serializan `AAAA-MM-DD`); las marcas de tiempo
 * (`creadoEn`, `actualizadoEn`) se conservan como texto ISO tal como las entrega la base.
 */

/** Identificador opaco (uuid en la base de datos). */
typealias Id = String

@Serializable
enum class Rol(val valor: String) {
    @SerialName("admin") ADMIN("admin"),
    @SerialName("abogado") ABOGADO("abogado");

    companion object {
        fun deValor(v: String): Rol? = entries.firstOrNull { it.valor == v }
    }
}

@Serializable
enum class EstadoExpediente(val valor: String) {
    @SerialName("activo") ACTIVO("activo"),
    @SerialName("archivado") ARCHIVADO("archivado"),
}

@Serializable
enum class OrigenAccion(val valor: String) {
    @SerialName("manual") MANUAL("manual"),
    @SerialName("visita") VISITA("visita"),
    @SerialName("whatsapp") WHATSAPP("whatsapp"),
    @SerialName("notificacion") NOTIFICACION("notificacion"),
    @SerialName("cej") CEJ("cej"),
}

@Serializable
data class Miembro(
    val id: Id = "",
    @SerialName("user_id") val userId: Id,
    @SerialName("org_id") val orgId: Id = "",
    val nombre: String,
    val email: String,
    val telefono: String? = null,
    val rol: Rol,
)

@Serializable
data class Expediente(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    val numero: String,
    val codigo: String? = null,
    val via: ViaId,
    val etapa: String? = null,
    val estado: EstadoExpediente,
    val distrito: String? = null,
    val organo: String? = null,
    val especialista: String? = null,
    val demandante: String? = null,
    val demandado: String? = null,
    val cliente: String? = null,
    val materia: String? = null,
    @SerialName("monto_petitorio") val montoPetitorio: Double? = null,
    @SerialName("monto_sentenciado") val montoSentenciado: Double? = null,
    @SerialName("estado_proceso") val estadoProceso: String? = null,
    @SerialName("ultimo_acto") val ultimoActo: String? = null,
    @SerialName("fecha_ultimo_acto") val fechaUltimoActo: LocalDate? = null,
    @SerialName("actuacion_pendiente") val actuacionPendiente: String? = null,
    @SerialName("falta_realizar") val faltaRealizar: Boolean? = null,
    @SerialName("impulso_mau") val impulsoMau: String? = null,
    val documentacion: String? = null,
    @SerialName("ultima_revision_cej") val ultimaRevisionCej: LocalDate? = null,
    /** Carpeta de Drive asignada a mano (si no, se empareja por nombre del cliente) */
    @SerialName("drive_carpeta_id") val driveCarpetaId: String? = null,
    val notas: String? = null,
    val origen: String? = null,
    @SerialName("creado_en") val creadoEn: String = "",
    @SerialName("actualizado_en") val actualizadoEn: String = "",
)

@Serializable
enum class TipoAccion(val texto: String) {
    @SerialName("Escrito de impulso") ESCRITO_DE_IMPULSO("Escrito de impulso"),
    @SerialName("Pedido de sentencia / resolución") PEDIDO_DE_SENTENCIA("Pedido de sentencia / resolución"),
    @SerialName("Contestación de demanda") CONTESTACION_DE_DEMANDA("Contestación de demanda"),
    @SerialName("Absolución de traslado") ABSOLUCION_DE_TRASLADO("Absolución de traslado"),
    @SerialName("Subsanación") SUBSANACION("Subsanación"),
    @SerialName("Apelación / recurso") APELACION_RECURSO("Apelación / recurso"),
    @SerialName("Apersonamiento") APERSONAMIENTO("Apersonamiento"),
    @SerialName("Alegatos") ALEGATOS("Alegatos"),
    @SerialName("Revisión en CEJ") REVISION_EN_CEJ("Revisión en CEJ"),
    @SerialName("Revisión de casilla electrónica") REVISION_DE_CASILLA("Revisión de casilla electrónica"),
    @SerialName("Visita al despacho / cita con especialista") VISITA_AL_DESPACHO("Visita al despacho / cita con especialista"),
    @SerialName("Llamada o correo al juzgado") LLAMADA_O_CORREO("Llamada o correo al juzgado"),
    @SerialName("Audiencia") AUDIENCIA("Audiencia"),
    @SerialName("Pago de arancel / tasa") PAGO_DE_ARANCEL("Pago de arancel / tasa"),
    @SerialName("Otra") OTRA("Otra");

    companion object {
        fun deTexto(t: String): TipoAccion? = entries.firstOrNull { it.texto == t }
    }
}

/** `TIPOS_ACCION` del TS (mismo orden). */
val TIPOS_ACCION: List<TipoAccion> = TipoAccion.entries

@Serializable
data class Accion(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    @SerialName("expediente_id") val expedienteId: Id,
    val fecha: LocalDate,
    val tipo: TipoAccion,
    val descripcion: String,
    val responsable: String,
    val cargo: String? = null,
    val proxima: String? = null,
    @SerialName("proxima_fecha") val proximaFecha: LocalDate? = null,
    @SerialName("proxima_cumplida") val proximaCumplida: Boolean = false,
    @SerialName("etapa_nueva") val etapaNueva: String? = null,
    @SerialName("notificacion_id") val notificacionId: Id? = null,
    @SerialName("visita_id") val visitaId: Id? = null,
    @SerialName("mensaje_id") val mensajeId: Id? = null,
    val origen: OrigenAccion = OrigenAccion.MANUAL,
    @SerialName("creado_por") val creadoPor: Id? = null,
    @SerialName("creado_en") val creadoEn: String = "",
)

@Serializable
enum class EstadoNotificacion(val valor: String) {
    @SerialName("pendiente") PENDIENTE("pendiente"),
    @SerialName("atendida") ATENDIDA("atendida"),
}

@Serializable
enum class OrigenNotificacion(val valor: String) {
    @SerialName("manual") MANUAL("manual"),
    @SerialName("gmail") GMAIL("gmail"),
}

@Serializable
data class Notificacion(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    @SerialName("expediente_id") val expedienteId: Id? = null,
    val numero: String,
    val asunto: String,
    val recibido: LocalDate,
    val casilla: Boolean,
    @SerialName("acto_id") val actoId: String? = null,
    val efecto: LocalDate? = null,
    val vencimiento: LocalDate? = null,
    val resumen: String? = null,
    val texto: String? = null,
    val estado: EstadoNotificacion,
    @SerialName("atendida_en") val atendidaEn: LocalDate? = null,
    val origen: OrigenNotificacion,
    /** Identificador del correo de origen (Gmail), para no registrarlo dos veces */
    @SerialName("origen_ref") val origenRef: String? = null,
    @SerialName("creado_en") val creadoEn: String = "",
)

/** Referencia de los avisos detectados al leer la ficha del CEJ */
const val PREFIJO_CEJ = "cej:"

/** Aviso visto en el CEJ: `recibido` es el día en que se vio, NO la fecha de notificación. */
val Notificacion.esAvisoCej: Boolean get() = origenRef?.startsWith(PREFIJO_CEJ) == true

@Serializable
enum class TipoMovimientoCej(val valor: String) {
    /** Acto del juzgado */
    @SerialName("resolucion") RESOLUCION("resolucion"),

    /** Escrito de parte */
    @SerialName("ingreso") INGRESO("ingreso"),
}

/** Actuación del expediente leída de la ficha del CEJ */
@Serializable
data class MovimientoCej(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    @SerialName("expediente_id") val expedienteId: Id,
    val huella: String,
    val tipo: TipoMovimientoCej,
    val fecha: LocalDate,
    val acto: String? = null,
    val resolucion: String? = null,
    val sumilla: String? = null,
    @SerialName("creado_en") val creadoEn: String = "",
)

@Serializable
enum class TipoAudiencia(val texto: String) {
    @SerialName("Conciliación") CONCILIACION("Conciliación"),
    @SerialName("Juzgamiento") JUZGAMIENTO("Juzgamiento"),
    @SerialName("Única") UNICA("Única"),
    @SerialName("Pruebas") PRUEBAS("Pruebas"),
    @SerialName("Preliminar / saneamiento") PRELIMINAR_SANEAMIENTO("Preliminar / saneamiento"),
    @SerialName("Vista de la causa") VISTA_DE_LA_CAUSA("Vista de la causa"),
    @SerialName("Informe oral") INFORME_ORAL("Informe oral"),
    @SerialName("Control de acusación") CONTROL_DE_ACUSACION("Control de acusación"),
    @SerialName("Prisión preventiva") PRISION_PREVENTIVA("Prisión preventiva"),
    @SerialName("Juicio oral") JUICIO_ORAL("Juicio oral"),
    @SerialName("Lectura de sentencia") LECTURA_DE_SENTENCIA("Lectura de sentencia"),
    @SerialName("Otra") OTRA("Otra");

    companion object {
        fun deTexto(t: String): TipoAudiencia? = entries.firstOrNull { it.texto == t }
    }
}

val TIPOS_AUDIENCIA: List<TipoAudiencia> = TipoAudiencia.entries

@Serializable
enum class ModalidadAudiencia(val valor: String) {
    @SerialName("virtual") VIRTUAL("virtual"),
    @SerialName("presencial") PRESENCIAL("presencial"),
    @SerialName("mixta") MIXTA("mixta"),
}

@Serializable
enum class EstadoAudiencia(val valor: String) {
    @SerialName("programada") PROGRAMADA("programada"),
    @SerialName("realizada") REALIZADA("realizada"),
    @SerialName("reprogramada") REPROGRAMADA("reprogramada"),
    @SerialName("frustrada") FRUSTRADA("frustrada"),
}

@Serializable
data class Audiencia(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    @SerialName("expediente_id") val expedienteId: Id,
    val tipo: TipoAudiencia,
    val fecha: LocalDate,
    /** HH:MM */
    val hora: String? = null,
    val modalidad: ModalidadAudiencia,
    val estado: EstadoAudiencia,
    val lugar: String? = null,
    val responsable: String? = null,
    val resolucion: String? = null,
    val notas: String? = null,
    @SerialName("creado_en") val creadoEn: String = "",
)

@Serializable
data class VisitaItem(
    val id: Id = "",
    @SerialName("visita_id") val visitaId: Id = "",
    @SerialName("expediente_id") val expedienteId: Id,
    val motivo: String,
    val resultado: String? = null,
    val hecho: Boolean,
    @SerialName("accion_id") val accionId: Id? = null,
)

@Serializable
enum class EstadoVisita(val valor: String) {
    @SerialName("programada") PROGRAMADA("programada"),
    @SerialName("realizada") REALIZADA("realizada"),
}

@Serializable
data class Visita(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    val fecha: LocalDate,
    val responsable: String,
    @SerialName("juzgado_clave") val juzgadoClave: String,
    val juzgado: String,
    val distrito: String? = null,
    val sede: String? = null,
    val estado: EstadoVisita,
    val items: List<VisitaItem> = emptyList(),
    @SerialName("creado_en") val creadoEn: String = "",
)

@Serializable
data class Juzgado(
    val clave: String,
    @SerialName("org_id") val orgId: Id = "",
    val nombre: String,
    val sede: String? = null,
)

@Serializable
data class TelefonoEquipo(val telefono: String, val nombre: String)

@Serializable
data class ConfigOrg(
    @SerialName("org_id") val orgId: Id,
    @SerialName("dias_sin_movimiento") val diasSinMovimiento: Int,
    @SerialName("dias_inhabiles") val diasInhabiles: List<LocalDate> = emptyList(),
    /** Teléfonos autorizados para WhatsApp: últimos 9 dígitos → nombre */
    @SerialName("equipo_whatsapp") val equipoWhatsapp: List<TelefonoEquipo> = emptyList(),
    /** Dirección del script de Google que lista el Drive del estudio */
    @SerialName("drive_url") val driveUrl: String? = null,
    @SerialName("drive_token") val driveToken: String? = null,
    /** Script de Google que lee los avisos del SINOE en Gmail */
    @SerialName("gmail_url") val gmailUrl: String? = null,
    @SerialName("gmail_token") val gmailToken: String? = null,
    /** Membrete de los escritos en Word */
    @SerialName("membrete_titulo") val membreteTitulo: String? = null,
    @SerialName("membrete_detalle") val membreteDetalle: String? = null,
    val ciudad: String? = null,
    /** Clave de la dirección del calendario por suscripción (.ics) */
    @SerialName("token_calendario") val tokenCalendario: String? = null,
)

val TIPOS_ESCRITO: List<String> = listOf(
    "Escrito de impulso (solicita se provea o se dé trámite)",
    "Pedido de sentencia",
    "Solicita se expida auto de saneamiento",
    "Solicita se fijen puntos controvertidos y se admitan medios probatorios",
    "Solicita programación de audiencia",
    "Solicita declaración de rebeldía",
    "Solicita requerimiento de cumplimiento bajo apercibimiento",
    "Solicita elevación de autos al superior",
    "Se tenga presente",
    "Otro",
)
