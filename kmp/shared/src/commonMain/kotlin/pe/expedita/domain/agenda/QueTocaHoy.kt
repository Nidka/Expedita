package pe.expedita.domain.agenda

import kotlinx.datetime.LocalDate
import pe.expedita.domain.Accion
import pe.expedita.domain.Audiencia
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.EstadoVisita
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.domain.Notificacion
import pe.expedita.domain.Visita
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.VIAS
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.domain.shared.parsearFechaISO
import pe.expedita.domain.shared.cortar
import pe.expedita.domain.shared.sumarDias

const val ABANDONO_AVISO_DIAS = 90
const val ABANDONO_RIESGO_DIAS = 120

enum class Severidad(val valor: String, val peso: Int) {
    VENCIDO("vencido", 0),
    URGENTE("urgente", 1000),
    PROXIMO("proximo", 2000),
    INFO("info", 3000),
}

enum class TipoPendiente(val valor: String) {
    NOTIFICACION("notificacion"),
    PROXIMA("proxima"),
    AUDIENCIA("audiencia"),
    VISITA("visita"),
    ABANDONO("abandono"),
    SIN_MOVIMIENTO("sin-movimiento"),
}

data class Pendiente(
    val clave: String,
    val tipo: TipoPendiente,
    val severidad: Severidad,
    val titulo: String,
    val detalle: String,
    val fecha: LocalDate? = null,
    val expedienteId: Id? = null,
    /** Para ordenar: menor = más urgente */
    val orden: Int,
)

data class Indicadores(
    val notificacionesPendientes: Int,
    val plazosVencidos: Int,
    val plazosPorVencer: Int,
    val sinMovimiento: Int,
)

data class Snapshot(
    val expedientes: List<Expediente>,
    val acciones: List<Accion>,
    val notificaciones: List<Notificacion>,
    val audiencias: List<Audiencia>,
    val visitas: List<Visita>,
)

data class Contexto(
    val hoy: LocalDate,
    val calendario: CalendarioHabil,
    val diasSinMovimiento: Int,
)

private fun severidadPorHabiles(restantes: Int): Severidad = when {
    restantes < 0 -> Severidad.VENCIDO
    restantes <= 3 -> Severidad.URGENTE
    else -> Severidad.PROXIMO
}

/** Fecha de la última acción de cada expediente, calculada una sola vez (evita recorrer todas las acciones por expediente). */
typealias IndiceUltimaAccion = Map<Id, LocalDate>

fun indiceUltimaAccion(acciones: List<Accion>): IndiceUltimaAccion {
    val m = HashMap<Id, LocalDate>()
    for (a in acciones) {
        val previa = m[a.expedienteId]
        if (previa == null || a.fecha > previa) m[a.expedienteId] = a.fecha
    }
    return m
}

/** Los primeros 10 caracteres de la marca de creación (`creadoEn.slice(0, 10)`) como fecha, si lo son. */
private fun fechaDeCreacion(exp: Expediente): LocalDate? = parsearFechaISO(exp.creadoEn.cortar(0, 10))

/** Fecha del último movimiento conocido: última acción o último acto del cuadro. */
fun ultimoMovimiento(exp: Expediente, acciones: List<Accion>): LocalDate? {
    var ultima = exp.fechaUltimoActo
    for (a in acciones) if (a.expedienteId == exp.id && (ultima == null || a.fecha > ultima)) ultima = a.fecha
    return ultima ?: fechaDeCreacion(exp)
}

fun ultimoMovimiento(exp: Expediente, indice: IndiceUltimaAccion): LocalDate? {
    var ultima = exp.fechaUltimoActo
    val f = indice[exp.id]
    if (f != null && (ultima == null || f > ultima)) ultima = f
    return ultima ?: fechaDeCreacion(exp)
}

enum class NivelAbandono { AVISO, RIESGO }

data class EstadoMovimiento(
    val dias: Int,
    val sinMovimiento: Boolean,
    val abandono: NivelAbandono? = null,
)

private fun estadoMovimiento(exp: Expediente, ultimo: LocalDate?, ctx: Contexto): EstadoMovimiento? {
    if (exp.estado != EstadoExpediente.ACTIVO) return null
    if (ultimo == null) return null
    val dias = diferenciaDias(ultimo, ctx.hoy)
    val abandono = if (VIAS[exp.via]?.abandono == true) {
        when {
            dias >= ABANDONO_RIESGO_DIAS -> NivelAbandono.RIESGO
            dias >= ABANDONO_AVISO_DIAS -> NivelAbandono.AVISO
            else -> null
        }
    } else null
    return EstadoMovimiento(dias, dias >= ctx.diasSinMovimiento, abandono)
}

fun estadoMovimiento(exp: Expediente, acciones: List<Accion>, ctx: Contexto): EstadoMovimiento? {
    if (exp.estado != EstadoExpediente.ACTIVO) return null
    return estadoMovimiento(exp, ultimoMovimiento(exp, acciones), ctx)
}

fun estadoMovimiento(exp: Expediente, indice: IndiceUltimaAccion, ctx: Contexto): EstadoMovimiento? {
    if (exp.estado != EstadoExpediente.ACTIVO) return null
    return estadoMovimiento(exp, ultimoMovimiento(exp, indice), ctx)
}

data class ResultadoPendientes(val pendientes: List<Pendiente>, val indicadores: Indicadores)

fun calcularPendientes(s: Snapshot, ctx: Contexto): ResultadoPendientes {
    val hoy = ctx.hoy
    val cal = ctx.calendario
    val expPorId = s.expedientes.associateBy { it.id }
    fun etiqueta(id: Id?, numero: String? = null): String {
        val e = if (!id.isNullOrEmpty()) expPorId[id] else null
        return if (e != null) "${if (!e.codigo.isNullOrEmpty()) e.codigo + " · " else ""}${e.numero}" else (numero ?: "")
    }
    val out = ArrayList<Pendiente>()
    var plazosVencidos = 0
    var plazosPorVencer = 0

    for (n in s.notificaciones) {
        if (n.estado != EstadoNotificacion.PENDIENTE) continue
        val restantes = n.vencimiento?.let { cal.habilesEntre(hoy, it) }
        val sev = if (restantes == null) Severidad.URGENTE else severidadPorHabiles(restantes)
        if (sev == Severidad.VENCIDO) plazosVencidos++
        else if (sev == Severidad.URGENTE && restantes != null) plazosPorVencer++
        out.add(
            Pendiente(
                clave = "n:${n.id}",
                tipo = TipoPendiente.NOTIFICACION,
                severidad = sev,
                titulo = n.asunto.ifEmpty { "Notificación pendiente" },
                detalle = etiqueta(n.expedienteId, n.numero),
                fecha = n.vencimiento,
                expedienteId = n.expedienteId,
                orden = sev.peso + (restantes ?: 0),
            ),
        )
    }

    val limite7 = sumarDias(hoy, 7)
    for (a in s.acciones) {
        val proximaFecha = a.proximaFecha
        if (proximaFecha == null || a.proximaCumplida || a.proxima.isNullOrEmpty() || proximaFecha > limite7) continue
        val restantes = cal.habilesEntre(hoy, proximaFecha)
        val sev = severidadPorHabiles(restantes)
        if (sev == Severidad.VENCIDO) plazosVencidos++
        else if (sev == Severidad.URGENTE) plazosPorVencer++
        out.add(
            Pendiente(
                clave = "p:${a.id}",
                tipo = TipoPendiente.PROXIMA,
                severidad = sev,
                titulo = a.proxima,
                detalle = etiqueta(a.expedienteId),
                fecha = proximaFecha,
                expedienteId = a.expedienteId,
                orden = sev.peso + restantes,
            ),
        )
    }

    for (au in s.audiencias) {
        if (au.estado != EstadoAudiencia.PROGRAMADA) continue
        val dias = diferenciaDias(hoy, au.fecha)
        if (dias < 0 || dias > 7) continue
        out.add(
            Pendiente(
                clave = "a:${au.id}",
                tipo = TipoPendiente.AUDIENCIA,
                severidad = if (dias <= 1) Severidad.URGENTE else Severidad.PROXIMO,
                titulo = "Audiencia de ${au.tipo.texto.lowercase()}",
                detalle = "${etiqueta(au.expedienteId)}${if (!au.hora.isNullOrEmpty()) " · ${au.hora}" else ""} · ${au.modalidad.valor}",
                fecha = au.fecha,
                expedienteId = au.expedienteId,
                orden = (if (dias <= 1) Severidad.URGENTE.peso else Severidad.PROXIMO.peso) + dias,
            ),
        )
    }

    for (v in s.visitas) {
        if (v.estado != EstadoVisita.PROGRAMADA) continue
        val dias = diferenciaDias(hoy, v.fecha)
        if (dias < 0 || dias > 3) continue
        out.add(
            Pendiente(
                clave = "v:${v.id}",
                tipo = TipoPendiente.VISITA,
                severidad = Severidad.PROXIMO,
                titulo = "Visita: ${v.juzgado}",
                detalle = "${v.responsable} · ${v.items.size} ${if (v.items.size == 1) "expediente" else "expedientes"}",
                fecha = v.fecha,
                orden = Severidad.PROXIMO.peso + dias,
            ),
        )
    }

    var sinMovimiento = 0
    val ultimas = indiceUltimaAccion(s.acciones)
    for (e in s.expedientes) {
        val m = estadoMovimiento(e, ultimas, ctx) ?: continue
        if (m.sinMovimiento) sinMovimiento++
        if (m.abandono != null) {
            val riesgo = m.abandono == NivelAbandono.RIESGO
            out.add(
                Pendiente(
                    clave = "ab:${e.id}",
                    tipo = TipoPendiente.ABANDONO,
                    severidad = if (riesgo) Severidad.VENCIDO else Severidad.URGENTE,
                    titulo = if (riesgo) "Riesgo de abandono (CPC art. 346)" else "Aviso de abandono",
                    detalle = "${etiqueta(e.id)} · ${m.dias} días sin impulso",
                    expedienteId = e.id,
                    orden = (if (riesgo) Severidad.VENCIDO.peso else Severidad.URGENTE.peso) - m.dias,
                ),
            )
        } else if (m.sinMovimiento) {
            out.add(
                Pendiente(
                    clave = "sm:${e.id}",
                    tipo = TipoPendiente.SIN_MOVIMIENTO,
                    severidad = Severidad.INFO,
                    titulo = "Sin movimiento",
                    detalle = "${etiqueta(e.id)} · ${m.dias} días",
                    expedienteId = e.id,
                    orden = Severidad.INFO.peso - m.dias,
                ),
            )
        }
    }

    val ordenados = out.sortedBy { it.orden }
    return ResultadoPendientes(
        pendientes = ordenados,
        indicadores = Indicadores(
            notificacionesPendientes = s.notificaciones.count { it.estado == EstadoNotificacion.PENDIENTE },
            plazosVencidos = plazosVencidos,
            plazosPorVencer = plazosPorVencer,
            sinMovimiento = sinMovimiento,
        ),
    )
}
