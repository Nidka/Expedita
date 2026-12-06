package pe.expedita.domain

import kotlinx.datetime.LocalDate
import pe.expedita.domain.agenda.Contexto
import pe.expedita.domain.agenda.IndiceUltimaAccion
import pe.expedita.domain.agenda.estadoMovimiento
import pe.expedita.domain.shared.diferenciaDias
import pe.expedita.domain.shared.ESPACIO
import pe.expedita.domain.shared.redondear
import pe.expedita.domain.shared.sumarDias

data class IndicadoresPanel(
    val activos: Int,
    /** Activos con al menos una acción en los últimos 30 días */
    val impulsados30: Int,
    val porcentajeImpulsados: Int?,
    val sinMovimiento: Int,
    val plazosSemana: Int,
    val vencidos: Int,
    val audiencias30: Int,
)

data class ExpedienteQuieto(val id: String, val codigo: String?, val numero: String, val cliente: String?, val dias: Int)

/** Panel del estudio: el estado de la cartera de un vistazo (no reemplaza a «Hoy», que es la lista de tareas). */
data class Panel(
    val indicadores: IndicadoresPanel,
    /** Acciones por semana, últimas 12 semanas (incluida la actual) */
    val semanas: List<SemanaConteo>,
    val porEtapa: List<FilaConteo>,
    val porMateria: List<FilaConteo>,
    /** Activos según días desde el último movimiento */
    val antiguedad: List<FilaConteo>,
    val masQuietos: List<ExpedienteQuieto>,
    val porResponsable30: List<FilaConteo>,
)

/** Tramos de antigüedad: nombre, mínimo y máximo de días (inclusive). */
data class Tramo(val nombre: String, val min: Int, val max: Int)

val TRAMOS: List<Tramo> = listOf(
    Tramo("0 a 15 días", 0, 15),
    Tramo("16 a 30 días", 16, 30),
    Tramo("31 a 60 días", 31, 60),
    Tramo("61 a 90 días", 61, 90),
    Tramo("Más de 90 días", 91, Int.MAX_VALUE),
)

private val RE_ESPACIOS = Regex("[$ESPACIO]+")

private fun materia(e: Expediente): String {
    val m = (e.materia ?: "").replace(RE_ESPACIOS, " ").trim()
    return if (m.isNotEmpty()) m.take(1).uppercase() + m.drop(1).lowercase() else "Sin materia"
}

fun calcularPanel(
    d: DatosReporte,
    ctx: Contexto,
    ultimas: IndiceUltimaAccion,
): Panel {
    val hoy = ctx.hoy
    val activos = d.expedientes.filter { it.estado == EstadoExpediente.ACTIVO }
    val hace30 = sumarDias(hoy, -29)
    val en7 = sumarDias(hoy, 7)
    val en30 = sumarDias(hoy, 30)

    val movimientos = activos.map { it to estadoMovimiento(it, ultimas, ctx) }
    val impulsados30 = activos.count { e -> ultimas[e.id]?.let { it >= hace30 } ?: false }

    val pendientes = d.notificaciones.filter { it.estado == EstadoNotificacion.PENDIENTE && it.vencimiento != null }
    val recientes = d.acciones.filter { it.fecha >= hace30 && it.fecha <= hoy }

    // 12 semanas completas, con ceros
    val inicio: LocalDate = sumarDias(lunesDe(hoy), -7 * 11)
    val conteos = IntArray(12)
    for (a in d.acciones) {
        if (a.fecha < inicio || a.fecha > hoy) continue
        val i = divisionPiso(diferenciaDias(inicio, a.fecha), 7)
        if (i in conteos.indices) conteos[i]++
    }
    val semanas = List(12) { i -> SemanaConteo(sumarDias(inicio, 7 * i), conteos[i]) }

    val antiguedad = TRAMOS.map { t ->
        FilaConteo(t.nombre, movimientos.count { (_, m) -> m != null && m.dias >= t.min && m.dias <= t.max })
    }

    return Panel(
        indicadores = IndicadoresPanel(
            activos = activos.size,
            impulsados30 = impulsados30,
            porcentajeImpulsados = if (activos.isNotEmpty()) redondear(impulsados30.toDouble() / activos.size * 100) else null,
            sinMovimiento = movimientos.count { (_, m) -> m?.sinMovimiento == true },
            plazosSemana = pendientes.count { it.vencimiento!! >= hoy && it.vencimiento <= en7 },
            vencidos = pendientes.count { it.vencimiento!! < hoy },
            audiencias30 = d.audiencias.count { it.estado == EstadoAudiencia.PROGRAMADA && it.fecha >= hoy && it.fecha <= en30 },
        ),
        semanas = semanas,
        porEtapa = contar(activos.map { it.etapa.takeUnless { e -> e.isNullOrEmpty() } ?: "Sin etapa" }),
        porMateria = contar(activos.map(::materia)),
        antiguedad = antiguedad,
        masQuietos = movimientos
            .filter { (_, m) -> m != null }
            .sortedByDescending { (_, m) -> m!!.dias }
            .take(8)
            .map { (e, m) ->
                ExpedienteQuieto(e.id, e.codigo, e.numero, e.cliente.takeUnless { it.isNullOrEmpty() } ?: e.demandante, m!!.dias)
            },
        porResponsable30 = contar(recientes.map { it.responsable.ifEmpty { "Sin responsable" } }),
    )
}

/** División entera hacia −∞ (equivale a `Math.floor(a / b)` de JS para enteros). */
private fun divisionPiso(a: Int, b: Int): Int = if (a >= 0) a / b else -((-a + b - 1) / b)
