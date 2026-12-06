package pe.expedita.domain.avance

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pe.expedita.domain.Accion
import pe.expedita.domain.Audiencia
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.ModalidadAudiencia
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.shared.oSiVacio
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Enlace privado y revocable para que el cliente vea el avance de su expediente (RF-40). */
@Serializable
data class EnlaceCliente(
    val id: String = "",
    @SerialName("expediente_id") val expedienteId: String,
    val token: String,
    val expira: LocalDate? = null,
    val revocado: Boolean,
    @SerialName("creado_en") val creadoEn: String = "",
)

@Serializable
data class MovimientoCliente(val fecha: LocalDate, val tipo: String)

@Serializable
data class AudienciaCliente(
    val fecha: LocalDate,
    val hora: String? = null,
    val tipo: String,
    val modalidad: ModalidadAudiencia,
)

/**
 * Lo que ve el cliente: datos generales, tipo y fecha de cada movimiento (nunca el detalle interno,
 * notas ni responsables) y sus audiencias programadas. La misma regla vive en la función SQL `avance_cliente`.
 */
@Serializable
data class AvanceCliente(
    val estudio: String,
    val numero: String,
    val cliente: String? = null,
    val materia: String? = null,
    val via: ViaId,
    val etapa: String? = null,
    val estado: EstadoExpediente,
    val organo: String? = null,
    val expira: LocalDate? = null,
    val movimientos: List<MovimientoCliente>,
    val audiencias: List<AudienciaCliente>,
)

const val MAX_MOVIMIENTOS = 12

fun enlaceVigente(revocado: Boolean, expira: LocalDate?, hoy: LocalDate): Boolean =
    !revocado && (expira == null || expira >= hoy)

fun enlaceVigente(e: EnlaceCliente, hoy: LocalDate): Boolean = enlaceVigente(e.revocado, e.expira, hoy)

fun construirAvance(
    estudio: String,
    exp: Expediente,
    acciones: List<Accion>,
    audiencias: List<Audiencia>,
    hoy: LocalDate,
    expira: LocalDate? = null,
): AvanceCliente = AvanceCliente(
    estudio = estudio,
    numero = exp.numero,
    cliente = exp.cliente.oSiVacio(exp.demandante),
    materia = exp.materia,
    via = exp.via,
    etapa = exp.etapa,
    estado = exp.estado,
    organo = exp.organo,
    expira = expira,
    movimientos = acciones
        .filter { it.expedienteId == exp.id }
        .sortedWith { a, b ->
            val c = b.fecha.compareTo(a.fecha)
            if (c != 0) c else b.creadoEn.compareTo(a.creadoEn)
        }
        .take(MAX_MOVIMIENTOS)
        .map { MovimientoCliente(it.fecha, it.tipo.texto) },
    audiencias = audiencias
        .filter { it.expedienteId == exp.id && it.estado == EstadoAudiencia.PROGRAMADA && it.fecha >= hoy }
        .sortedWith { a, b ->
            val c = a.fecha.compareTo(b.fecha)
            if (c != 0) c else (a.hora ?: "").compareTo(b.hora ?: "")
        }
        .map { AudienciaCliente(it.fecha, it.hora, it.tipo.texto, it.modalidad) },
)

/**
 * Token de 256 bits en base64url (43 caracteres): imposible de adivinar.
 *
 * Kotlin común no ofrece un generador criptográfico propio; por defecto se toman 32 bytes de dos
 * [Uuid.random] (respaldados por el generador seguro de cada plataforma), lo que da 244 bits
 * aleatorios (se pierden los bits fijos de versión/variante). Se puede inyectar [aleatorios]
 * (p. ej. SecureRandom/crypto.getRandomValues) para obtener los 256 bits completos.
 */
@OptIn(ExperimentalEncodingApi::class, ExperimentalUuidApi::class)
fun generarToken(aleatorios: (Int) -> ByteArray = { n ->
    val bytes = ByteArray(n)
    var i = 0
    while (i < n) {
        val u = Uuid.random().toByteArray()
        val k = minOf(u.size, n - i)
        u.copyInto(bytes, i, 0, k)
        i += k
    }
    bytes
}): String = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(aleatorios(32))
