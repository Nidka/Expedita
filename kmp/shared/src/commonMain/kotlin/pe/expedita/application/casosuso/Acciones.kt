package pe.expedita.application.casosuso

import kotlinx.datetime.LocalDate
import pe.expedita.application.Cambios
import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.domain.Accion
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.TipoAccion

data class RegistrarAccionCmd(
    val expedienteId: Id,
    val fecha: LocalDate,
    val tipo: TipoAccion,
    val descripcion: String,
    val responsable: String,
    val cargo: String? = null,
    val proxima: String? = null,
    val proximaFecha: LocalDate? = null,
    val etapaNueva: String? = null,
    val notificacionId: Id? = null,
    val visitaId: Id? = null,
    val mensajeId: Id? = null,
    val origen: OrigenAccion? = null,
    /** Por defecto, la acción cumple las próximas abiertas. Una revisión «sin novedad» no las cumple. */
    val cumplirProximas: Boolean? = null,
)

/**
 * RF-12, RF-13, RF-14, RF-10:
 * crea la acción, cumple las próximas acciones abiertas del expediente,
 * cambia la etapa si corresponde y marca atendida la notificación que origina.
 */
suspend fun registrarAccion(c: Contenedor, cmd: RegistrarAccionCmd): Accion {
    if (cmd.descripcion.trim().isEmpty()) throw ErrorDeNegocio("Escribe el detalle de la acción.")
    if (cmd.proximaFecha != null && cmd.proxima?.trim().isNullOrEmpty()) throw ErrorDeNegocio("Indica cuál es la próxima acción.")

    val accion = c.acciones.crear(
        Accion(
            expedienteId = cmd.expedienteId,
            fecha = cmd.fecha,
            tipo = cmd.tipo,
            descripcion = cmd.descripcion.trim(),
            responsable = cmd.responsable.trim(),
            cargo = cmd.cargo?.trim()?.ifEmpty { null },
            proxima = cmd.proxima?.trim()?.ifEmpty { null },
            proximaFecha = cmd.proximaFecha,
            proximaCumplida = false,
            etapaNueva = cmd.etapaNueva,
            notificacionId = cmd.notificacionId,
            visitaId = cmd.visitaId,
            mensajeId = cmd.mensajeId,
            origen = cmd.origen ?: OrigenAccion.MANUAL,
        ),
    )

    if (cmd.cumplirProximas != false) c.acciones.cumplirProximasAbiertas(cmd.expedienteId, accion.id)

    val cambiosExp = Cambios<Expediente>()
    if (!cmd.etapaNueva.isNullOrEmpty()) cambiosExp.fijar("etapa", cmd.etapaNueva)
    if (cmd.tipo == TipoAccion.REVISION_EN_CEJ) cambiosExp.fijar("ultima_revision_cej", cmd.fecha)
    if (!cambiosExp.estaVacio()) c.expedientes.actualizar(cmd.expedienteId, cambiosExp)

    if (cmd.notificacionId != null) {
        c.notificaciones.actualizar(
            cmd.notificacionId,
            Cambios<Notificacion>().fijar("estado", EstadoNotificacion.ATENDIDA.valor).fijar("atendida_en", cmd.fecha),
        )
    }
    return accion
}

/**
 * Valor explícito de un campo en un cambio parcial. Un [CambiosAccion] con el campo en `null`
 * significa «no tocar»; con `Campo(null)` significa «borrar el valor».
 */
data class Campo<out T>(val valor: T)

/** `Partial<Pick<Accion, 'fecha' | 'tipo' | 'descripcion' | 'responsable' | 'cargo' | 'proxima' | 'proximaFecha' | 'proximaCumplida'>>` */
data class CambiosAccion(
    val fecha: LocalDate? = null,
    val tipo: TipoAccion? = null,
    val descripcion: String? = null,
    val responsable: String? = null,
    val cargo: Campo<String?>? = null,
    val proxima: Campo<String?>? = null,
    val proximaFecha: Campo<LocalDate?>? = null,
    val proximaCumplida: Boolean? = null,
)

/** RF-13: corrige una acción ya registrada. */
suspend fun editarAccion(c: Contenedor, id: Id, cambios: CambiosAccion): Accion {
    if (cambios.descripcion != null && cambios.descripcion.trim().isEmpty()) throw ErrorDeNegocio("El detalle no puede quedar vacío.")
    if (cambios.proximaFecha?.valor != null && cambios.proxima?.valor?.trim().isNullOrEmpty()) {
        throw ErrorDeNegocio("Indica cuál es la próxima acción.")
    }
    // Solo se envían los campos presentes: en Supabase un campo presente con `undefined` se borra (null).
    val limpio = Cambios<Accion>()
    cambios.fecha?.let { limpio.fijar("fecha", it) }
    cambios.tipo?.let { limpio.fijar("tipo", it.texto) }
    cambios.descripcion?.let { limpio.fijar("descripcion", it.trim()) }
    cambios.responsable?.let {
        val r = it.trim()
        if (r.isEmpty()) throw ErrorDeNegocio("Indica quién realizó la acción.")
        limpio.fijar("responsable", r)
    }
    cambios.cargo?.let { limpio.fijar("cargo", it.valor?.trim()?.ifEmpty { null }) }
    cambios.proxima?.let { limpio.fijar("proxima", it.valor?.trim()?.ifEmpty { null }) }
    cambios.proximaFecha?.let { limpio.fijar("proxima_fecha", it.valor) }
    cambios.proximaCumplida?.let { limpio.fijar("proxima_cumplida", it) }
    return c.acciones.actualizar(id, limpio)
}

data class ResultadoEliminarAccion(val notificacionReabierta: Boolean)

/**
 * Elimina una acción. Si había atendido una notificación y ninguna otra acción la atiende,
 * la notificación vuelve a quedar pendiente (para no perder su plazo).
 */
suspend fun eliminarAccion(c: Contenedor, accion: Accion): ResultadoEliminarAccion {
    c.acciones.eliminar(accion.id)
    val notificacionId = accion.notificacionId
    if (notificacionId.isNullOrEmpty()) return ResultadoEliminarAccion(false)
    val otras = c.acciones.listar().any { it.notificacionId == notificacionId }
    if (otras) return ResultadoEliminarAccion(false)
    c.notificaciones.actualizar(
        notificacionId,
        Cambios<Notificacion>().fijar("estado", EstadoNotificacion.PENDIENTE.valor).fijar("atendida_en", null as LocalDate?),
    )
    return ResultadoEliminarAccion(true)
}
