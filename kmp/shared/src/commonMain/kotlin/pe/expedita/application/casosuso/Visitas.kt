package pe.expedita.application.casosuso

import kotlinx.datetime.LocalDate
import pe.expedita.application.Cambios
import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.application.NuevoVisitaItem
import pe.expedita.domain.EstadoVisita
import pe.expedita.domain.Expediente
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.Visita
import pe.expedita.domain.VisitaItem
import pe.expedita.domain.visitas.juzgadoDe
import pe.expedita.domain.visitas.motivoVisita

data class ProgramarVisitasCmd(
    val expedientes: List<Expediente>,
    val fecha: LocalDate,
    val responsable: String,
    /** clave del juzgado → sede */
    val sedes: Map<String, String> = emptyMap(),
)

/** RF-23: crea una visita por juzgado con los expedientes elegidos. */
suspend fun programarVisitas(c: Contenedor, cmd: ProgramarVisitasCmd): List<Visita> {
    if (cmd.expedientes.isEmpty()) throw ErrorDeNegocio("Marca al menos un expediente.")
    if (cmd.responsable.trim().isEmpty()) throw ErrorDeNegocio("Indica quién irá.")
    val porJuzgado = LinkedHashMap<String, MutableList<Expediente>>()
    for (e in cmd.expedientes) porJuzgado.getOrPut(juzgadoDe(e).clave) { ArrayList() }.add(e)
    val creadas = ArrayList<Visita>()
    for ((clave, exps) in porJuzgado) {
        val j = juzgadoDe(exps[0])
        creadas.add(
            c.visitas.crearConItems(
                Visita(
                    fecha = cmd.fecha,
                    responsable = cmd.responsable.trim(),
                    juzgadoClave = clave,
                    juzgado = j.nombre,
                    distrito = j.distrito,
                    sede = cmd.sedes[clave],
                    estado = EstadoVisita.PROGRAMADA,
                ),
                exps.map { NuevoVisitaItem(expedienteId = it.id, motivo = motivoVisita(it), hecho = false) },
            ),
        )
    }
    return creadas
}

data class BorradorItemVisita(val resultado: String, val hecho: Boolean)

/**
 * RF-24: guarda lo anotado en el juzgado. Cada expediente con resultado genera la acción
 * «Visita al despacho / cita con especialista». La visita queda realizada cuando todo está marcado.
 */
suspend fun guardarResultadosVisita(c: Contenedor, visita: Visita, borrador: Map<String, BorradorItemVisita>): Int {
    var acciones = 0
    for (item in visita.items) {
        val b = borrador[item.id] ?: continue
        val resultado = b.resultado.trim()
        var accionId = item.accionId
        if (resultado.isNotEmpty() && accionId.isNullOrEmpty()) {
            val a = registrarAccion(
                c,
                RegistrarAccionCmd(
                    expedienteId = item.expedienteId,
                    fecha = visita.fecha,
                    tipo = TipoAccion.VISITA_AL_DESPACHO,
                    descripcion = "${visita.juzgado}: $resultado",
                    responsable = visita.responsable,
                    visitaId = visita.id,
                    origen = OrigenAccion.VISITA,
                ),
            )
            accionId = a.id
            acciones++
        }
        c.visitas.actualizarItem(
            item.id,
            Cambios<VisitaItem>()
                .fijar("resultado", resultado.ifEmpty { null })
                .fijar("hecho", b.hecho || resultado.isNotEmpty())
                .fijar("accion_id", accionId),
        )
    }
    val todos = visita.items.all { i ->
        val b = borrador[i.id]
        if (b != null) b.hecho || b.resultado.trim().isNotEmpty() else i.hecho
    }
    if (todos) c.visitas.actualizar(visita.id, Cambios<Visita>().fijar("estado", EstadoVisita.REALIZADA.valor))
    return acciones
}
