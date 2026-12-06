package pe.expedita.domain

import kotlinx.datetime.LocalDate
import pe.expedita.domain.shared.compararEs
import pe.expedita.domain.shared.diaSemana
import pe.expedita.domain.shared.redondear
import pe.expedita.domain.shared.sumarDias

data class FiltrosReporte(
    val desde: LocalDate,
    val hasta: LocalDate,
    val responsable: String? = null,
    val cliente: String? = null,
)

data class FilaConteo(val clave: String, val n: Int)

data class SemanaConteo(val inicio: LocalDate, val n: Int)

data class IndicadoresReporte(
    val acciones: Int,
    val expedientesImpulsados: Int,
    val notificacionesAtendidas: Int,
    /** % de notificaciones atendidas el día del vencimiento o antes (de las que tenían vencimiento) */
    val aTiempo: Int?,
    val audienciasRealizadas: Int,
)

data class FilaCliente(val cliente: String, val n: Int, val expedientes: Int, val ultima: LocalDate)

data class Reporte(
    val acciones: List<Accion>,
    val indicadores: IndicadoresReporte,
    val porSemana: List<SemanaConteo>,
    val porResponsable: List<FilaConteo>,
    val porTipo: List<FilaConteo>,
    val porCliente: List<FilaCliente>,
)

/** Datos de entrada de los reportes y del panel (el TS pasa un objeto con estas colecciones). */
data class DatosReporte(
    val acciones: List<Accion>,
    val notificaciones: List<Notificacion>,
    val audiencias: List<Audiencia>,
    val expedientes: List<Expediente>,
)

private const val SIN_CLIENTE = "Sin cliente"

/** Lunes de la semana de una fecha */
fun lunesDe(f: LocalDate): LocalDate = sumarDias(f, -((diaSemana(f) + 6) % 7))

fun contar(valores: List<String>): List<FilaConteo> {
    val m = LinkedHashMap<String, Int>()
    for (v in valores) m[v] = (m[v] ?: 0) + 1
    return m.entries.map { FilaConteo(it.key, it.value) }.sortedWith { a, b ->
        val c = b.n.compareTo(a.n)
        if (c != 0) c else compararEs(a.clave, b.clave)
    }
}

private class AcumuladoCliente(var n: Int, val exps: MutableSet<String>, var ultima: LocalDate)

fun calcularReporte(datos: DatosReporte, f: FiltrosReporte): Reporte {
    val expPorId = datos.expedientes.associateBy { it.id }
    fun clienteDe(id: String?): String {
        val e = if (!id.isNullOrEmpty()) expPorId[id] else null
        return e?.cliente?.takeIf { it.isNotEmpty() } ?: e?.demandante?.takeIf { it.isNotEmpty() } ?: SIN_CLIENTE
    }
    fun enPeriodo(d: LocalDate?): Boolean = d != null && d >= f.desde && d <= f.hasta
    fun delCliente(expId: String?): Boolean = f.cliente.isNullOrEmpty() || clienteDe(expId) == f.cliente

    val acciones = datos.acciones.filter {
        enPeriodo(it.fecha) && (f.responsable.isNullOrEmpty() || it.responsable == f.responsable) && delCliente(it.expedienteId)
    }
    val atendidas = datos.notificaciones.filter {
        it.estado == EstadoNotificacion.ATENDIDA && enPeriodo(it.atendidaEn) && delCliente(it.expedienteId)
    }
    val conPlazo = atendidas.filter { it.vencimiento != null }
    val aTiempo =
        if (conPlazo.isNotEmpty()) redondear(conPlazo.count { it.atendidaEn!! <= it.vencimiento!! }.toDouble() / conPlazo.size * 100) else null

    // Semanas completas del periodo, aunque no tengan acciones (el cero también informa)
    val porSemanaMapa = LinkedHashMap<LocalDate, Int>()
    var s = lunesDe(f.desde)
    while (s <= f.hasta) {
        porSemanaMapa[s] = 0
        s = sumarDias(s, 7)
    }
    // Muchas acciones comparten fecha: el lunes de cada fecha se calcula una sola vez
    val lunes = HashMap<LocalDate, LocalDate>()
    for (a in acciones) {
        val l = lunes.getOrPut(a.fecha) { lunesDe(a.fecha) }
        porSemanaMapa[l] = (porSemanaMapa[l] ?: 0) + 1
    }

    val clientes = LinkedHashMap<String, AcumuladoCliente>()
    for (a in acciones) {
        val k = clienteDe(a.expedienteId)
        val x = clientes.getOrPut(k) { AcumuladoCliente(0, HashSet(), a.fecha) }
        x.n++
        x.exps.add(a.expedienteId)
        if (a.fecha > x.ultima) x.ultima = a.fecha
    }

    return Reporte(
        acciones = acciones,
        indicadores = IndicadoresReporte(
            acciones = acciones.size,
            expedientesImpulsados = acciones.map { it.expedienteId }.toSet().size,
            notificacionesAtendidas = atendidas.size,
            aTiempo = aTiempo,
            audienciasRealizadas = datos.audiencias.count {
                it.estado == EstadoAudiencia.REALIZADA && enPeriodo(it.fecha) && delCliente(it.expedienteId)
            },
        ),
        porSemana = porSemanaMapa.entries.sortedBy { it.key }.map { SemanaConteo(it.key, it.value) },
        porResponsable = contar(acciones.map { it.responsable.ifEmpty { "Sin responsable" } }),
        porTipo = contar(acciones.map { it.tipo.texto }),
        porCliente = clientes.entries
            .map { (cliente, x) -> FilaCliente(cliente, x.n, x.exps.size, x.ultima) }
            .sortedWith { a, b ->
                val c = b.n.compareTo(a.n)
                if (c != 0) c else compararEs(a.cliente, b.cliente)
            },
    )
}

enum class Periodo(val valor: String) {
    ESTE_MES("este-mes"),
    MES_ANTERIOR("mes-anterior"),
    DIAS_30("30"),
    DIAS_90("90"),
    ESTE_ANIO("este-anio");

    companion object {
        fun deValor(v: String): Periodo? = entries.firstOrNull { it.valor == v }
    }
}

data class RangoFechas(val desde: LocalDate, val hasta: LocalDate)

fun rangoDePeriodo(p: Periodo, hoy: LocalDate): RangoFechas {
    val a = hoy.year
    val m = hoy.month.ordinal + 1
    fun primero(anio: Int, mes: Int) = LocalDate(anio, mes, 1)
    return when (p) {
        Periodo.ESTE_MES -> RangoFechas(primero(a, m), hoy)
        Periodo.MES_ANTERIOR -> {
            val (aa, mm) = if (m == 1) (a - 1) to 12 else a to (m - 1)
            RangoFechas(primero(aa, mm), sumarDias(primero(a, m), -1))
        }
        Periodo.DIAS_30 -> RangoFechas(sumarDias(hoy, -29), hoy)
        Periodo.DIAS_90 -> RangoFechas(sumarDias(hoy, -89), hoy)
        Periodo.ESTE_ANIO -> RangoFechas(LocalDate(a, 1, 1), hoy)
    }
}
