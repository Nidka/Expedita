package pe.expedita.application.casosuso

import kotlinx.datetime.LocalDate
import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Expediente
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.expediente.parsearNumeroExpediente
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.Computo
import pe.expedita.domain.plazos.buscarActo
import pe.expedita.domain.plazos.calcularVencimiento
import pe.expedita.domain.plazos.fechaEfecto
import pe.expedita.domain.plazos.viaPorEspecialidad
import pe.expedita.domain.shared.cortar

suspend fun calendarioDeOrg(c: Contenedor): CalendarioHabil {
    val feriados = c.config.feriados()
    val config = c.config.obtener()
    return CalendarioHabil(feriados, config.diasInhabiles)
}

data class RegistrarNotificacionCmd(
    val numero: String,
    val asunto: String,
    val recibido: LocalDate,
    val casilla: Boolean,
    val actoId: String? = null,
    /** Si la resolución fija su propio plazo, prevalece sobre el catálogo. */
    val vencimientoManual: LocalDate? = null,
    val resumen: String? = null,
    val texto: String? = null,
    val origen: OrigenNotificacion? = null,
    val origenRef: String? = null,
)

/** Previsualiza el cómputo sin guardar (para el formulario). */
fun previsualizarPlazo(cal: CalendarioHabil, recibido: LocalDate, casilla: Boolean, actoId: String?): Computo? {
    val acto = if (!actoId.isNullOrEmpty()) buscarActo(actoId) else null
    if (acto == null) return null
    return calcularVencimiento(cal, recibido, acto, casilla)
}

fun previsualizarPlazo(cal: CalendarioHabil, cmd: RegistrarNotificacionCmd): Computo? =
    previsualizarPlazo(cal, cmd.recibido, cmd.casilla, cmd.actoId)

data class ResultadoNotificacion(val notificacion: Notificacion, val expedienteCreado: Expediente? = null)

/**
 * RF-07 a RF-09: registra la notificación, calcula el plazo y crea el expediente si no existía.
 * Al registrar varias seguidas, [calendario] se pasa ya cargado para no pedirlo en cada una.
 */
suspend fun registrarNotificacion(c: Contenedor, cmd: RegistrarNotificacionCmd, calendario: CalendarioHabil? = null): ResultadoNotificacion {
    val num = parsearNumeroExpediente(cmd.numero)
        ?: throw ErrorDeNegocio("El número de expediente no tiene el formato del Poder Judicial.")

    var expediente = c.expedientes.porNumero(num.valor)
    var expedienteCreado: Expediente? = null
    if (expediente == null) {
        expediente = c.expedientes.crear(
            Expediente(
                numero = num.valor,
                via = viaPorEspecialidad(num.especialidad),
                estado = EstadoExpediente.ACTIVO,
                origen = "Notificación",
            ),
        )
        expedienteCreado = expediente
    }

    val cal = calendario ?: calendarioDeOrg(c)
    val computo = previsualizarPlazo(cal, cmd)
    val efecto = computo?.efecto ?: fechaEfecto(cal, cmd.recibido, cmd.casilla)

    val notificacion = c.notificaciones.crear(
        Notificacion(
            expedienteId = expediente.id,
            numero = num.valor,
            asunto = cmd.asunto.trim().ifEmpty { "Notificación" },
            recibido = cmd.recibido,
            casilla = cmd.casilla,
            actoId = cmd.actoId,
            efecto = efecto,
            vencimiento = cmd.vencimientoManual ?: computo?.vencimiento,
            resumen = cmd.resumen,
            texto = cmd.texto?.cortar(0, 20_000),
            estado = EstadoNotificacion.PENDIENTE,
            origen = cmd.origen ?: OrigenNotificacion.MANUAL,
            origenRef = cmd.origenRef,
        ),
    )
    return ResultadoNotificacion(notificacion, expedienteCreado)
}
