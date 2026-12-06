package pe.expedita.domain.expediente

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import pe.expedita.domain.Expediente
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.plazos.ETAPA_ARCHIVADO
import pe.expedita.domain.plazos.VIAS
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.plazos.viaPorEspecialidad
import pe.expedita.domain.shared.ESPACIO
import pe.expedita.domain.shared.cortar
import pe.expedita.domain.shared.parsearFechaISO
import pe.expedita.domain.shared.quitarTildes
import pe.expedita.domain.shared.textoJs
import pe.expedita.domain.shared.sumarDias
import kotlin.time.Instant

/**
 * Una fila del cuadro de expedientes, ya leída del Excel (claves = encabezados).
 * Los valores pueden ser texto, números (Double/Int/Long), [LocalDate] o [Instant] (fecha de Excel), o null.
 */
typealias FilaCuadro = Map<String, Any?>

/** Equivale a `Omit<Expediente, 'id' | 'orgId' | 'creadoEn' | 'actualizadoEn'>` del TS. */
data class ExpedienteImportado(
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
    val montoPetitorio: Double? = null,
    val montoSentenciado: Double? = null,
    val estadoProceso: String? = null,
    val ultimoActo: String? = null,
    val fechaUltimoActo: LocalDate? = null,
    val actuacionPendiente: String? = null,
    val faltaRealizar: Boolean? = null,
    val impulsoMau: String? = null,
    val documentacion: String? = null,
    val ultimaRevisionCej: LocalDate? = null,
    val driveCarpetaId: String? = null,
    val notas: String? = null,
    val origen: String? = null,
) {
    /** Entidad lista para insertar (el repositorio asigna id, organización y marcas de tiempo). */
    fun aExpediente(): Expediente = Expediente(
        numero = numero, codigo = codigo, via = via, etapa = etapa, estado = estado, distrito = distrito,
        organo = organo, especialista = especialista, demandante = demandante, demandado = demandado,
        cliente = cliente, materia = materia, montoPetitorio = montoPetitorio, montoSentenciado = montoSentenciado,
        estadoProceso = estadoProceso, ultimoActo = ultimoActo, fechaUltimoActo = fechaUltimoActo,
        actuacionPendiente = actuacionPendiente, faltaRealizar = faltaRealizar, impulsoMau = impulsoMau,
        documentacion = documentacion, ultimaRevisionCej = ultimaRevisionCej, driveCarpetaId = driveCarpetaId,
        notas = notas, origen = origen,
    )
}

data class FilaDescartada(val fila: Int, val motivo: String, val valor: String)
data class NumeroFusionado(val numero: String, val codigos: List<String>)

data class ResultadoImportacion(
    val expedientes: List<ExpedienteImportado>,
    val fusionados: List<NumeroFusionado>,
    val descartadas: List<FilaDescartada>,
    /** Expedientes que solo están en el cuadro actualizado (sin código interno). No se importan salvo que se pida. */
    val soloEnActualizado: List<ExpedienteImportado>,
)

/** Hojas que nunca se leen (la Hoja 8 contiene credenciales en texto plano). */
val HOJAS_PROHIBIDAS: List<Regex> = listOf(Regex("^hoja[$ESPACIO]*8$", RegexOption.IGNORE_CASE))

fun hojaPermitida(nombre: String): Boolean = HOJAS_PROHIBIDAS.none { it.matches(nombre.trim()) }

private val RE_NO_ALFANUM = Regex("[^a-z0-9]+")

fun normalizarEncabezado(h: String): String =
    quitarTildes(h)
        .lowercase()
        .replace("º", "")
        .replace("°", "")
        .replace(RE_NO_ALFANUM, " ")
        .trim()

private const val NUMERO_CRUDO = "numeroCrudo"

private val COLUMNAS: Map<String, String> = mapOf(
    "codigo" to "codigo",
    "n de expedientes" to NUMERO_CRUDO,
    "no de expedientes" to NUMERO_CRUDO,
    "n de expediente" to NUMERO_CRUDO,
    "distrito jurisdiccional" to "distrito",
    "juzgado" to "organo",
    "especialista" to "especialista",
    "demandante" to "demandante",
    "demandado" to "demandado",
    "cliente" to "cliente",
    "materia" to "materia",
    "monto de petitorio" to "montoPetitorio",
    "estado del proceso" to "estadoProceso",
    "ultimo acto procesal" to "ultimoActo",
    "fecha del ultimo acto procesal" to "fechaUltimoActo",
    "actuacion pendiente" to "actuacionPendiente",
    "falta realizar" to "faltaRealizar",
    "monto sentenciado" to "montoSentenciado",
    "impulso mau" to "impulsoMau",
    "documentacion fisica" to "documentacion",
)

private val RE_ESPACIOS = Regex("[$ESPACIO]+")


private fun texto(v: Any?): String? {
    if (v == null) return null
    val s = textoJs(v).replace(RE_ESPACIOS, " ").trim()
    return s.ifEmpty { null }
}

private val RE_NO_NUMERO = Regex("[^0-9.,-]")
private val RE_MILES = Regex(",(?=[0-9]{3}\\b)")

private fun numero(v: Any?): Double? {
    if (v is Number) return v.toDouble()
    val s = texto(v)?.replace(RE_NO_NUMERO, "")?.replace(RE_MILES, "")?.replaceFirst(",", ".")
    val n = if (!s.isNullOrEmpty()) s.toDoubleOrNull() else null
    return if (n != null && n.isFinite()) n else null
}

private val RE_FECHA_TEXTO = Regex("^([0-9]{1,2})[/.-]([0-9]{1,2})[/.-]([0-9]{2,4})")

/** Acepta fecha ([LocalDate]/[Instant]), número de serie de Excel o texto dd/mm/aaaa. */
fun fecha(v: Any?): LocalDate? {
    if (v is LocalDate) return v
    if (v is Instant) return v.toLocalDateTime(TimeZone.UTC).date
    if (v is Number && v.toDouble() > 20000 && v.toDouble() < 80000) {
        return sumarDias(LocalDate(1899, 12, 30), kotlin.math.floor(v.toDouble()).toInt())
    }
    val s = texto(v) ?: return null
    val m = RE_FECHA_TEXTO.find(s)
    if (m != null) {
        val g = m.groupValues
        val a = if (g[3].length == 2) "20${g[3]}" else g[3]
        return parsearFechaISO("$a-${g[2].padStart(2, '0')}-${g[1].padStart(2, '0')}")
    }
    return parsearFechaISO(s.cortar(0, 10))
}

private fun booleano(v: Any?): Boolean? {
    val s = texto(v)?.lowercase() ?: return null
    if (s in listOf("si", "sí", "x", "true", "1")) return true
    if (s in listOf("no", "false", "0")) return false
    return null
}

private val RE_GUIONES = Regex("[$ESPACIO]*-[$ESPACIO]*")

/** «la - 01 » → «LA-01» */
fun normalizarCodigo(c: String?): String? =
    c?.replace(RE_GUIONES, "-")?.replace(RE_ESPACIOS, " ")?.trim()?.uppercase()?.ifEmpty { null }

private val RE_CALIFICACION = Regex("calificaci|admisi")
private val RE_SENTENCIA = Regex("sentencia|sentenciado")
private val RE_APELACION = Regex("apelaci")
private val RE_CASACION = Regex("casaci")
private val RE_EJECUCION = Regex("ejecuci|consentida")
private val RE_CONCILIACION = Regex("CONCILIACION")
private val RE_JUZGAMIENTO = Regex("JUZGAMIENTO")

/** Anexo C: etapa según el «Estado del proceso». */
fun etapaDesdeEstado(estadoProceso: String?, ultimoActo: String?): String? {
    val e = (estadoProceso ?: "").lowercase()
    val acto = quitarTildes(ultimoActo ?: "").uppercase()
    if (RE_CALIFICACION.containsMatchIn(e)) return if (RE_CONCILIACION.containsMatchIn(acto)) "Audiencia de conciliación" else "Postulatoria"
    if (RE_SENTENCIA.containsMatchIn(e)) return "Sentencia"
    if (RE_APELACION.containsMatchIn(e)) return "Impugnación"
    if (RE_CASACION.containsMatchIn(e)) return "Casación"
    if (RE_EJECUCION.containsMatchIn(e)) return "Ejecución"
    if (RE_JUZGAMIENTO.containsMatchIn(acto)) return "Audiencia de juzgamiento"
    if (RE_CONCILIACION.containsMatchIn(acto)) return "Audiencia de conciliación"
    return null
}

private val RE_ARCHIVADO = Regex("archivad", RegexOption.IGNORE_CASE)

private class FilaLeida(val exp: ExpedienteImportado?, val crudo: String)

private fun filaAExpediente(fila: FilaCuadro): FilaLeida {
    val datos = HashMap<String, Any?>()
    for ((h, v) in fila) {
        val campo = COLUMNAS[normalizarEncabezado(h)]
        if (campo != null) datos[campo] = v
    }
    val crudo = texto(datos[NUMERO_CRUDO]) ?: ""
    val ext = extraerNumeroExpediente(crudo) ?: return FilaLeida(null, crudo)
    val estadoProceso = texto(datos["estadoProceso"])
    val ultimoActo = texto(datos["ultimoActo"])
    val archivado = RE_ARCHIVADO.containsMatchIn(estadoProceso ?: "")
    val via = viaPorEspecialidad(ext.numero.especialidad)
    val etapa = if (archivado) ETAPA_ARCHIVADO else etapaDesdeEstado(estadoProceso, ultimoActo)
    return FilaLeida(
        crudo = crudo,
        exp = ExpedienteImportado(
            numero = ext.numero.valor,
            codigo = normalizarCodigo(texto(datos["codigo"])),
            via = via,
            etapa = if (!etapa.isNullOrEmpty() && (etapa == ETAPA_ARCHIVADO || etapa in VIAS.getValue(via).etapas)) etapa else null,
            estado = if (archivado) EstadoExpediente.ARCHIVADO else EstadoExpediente.ACTIVO,
            distrito = texto(datos["distrito"]),
            organo = texto(datos["organo"]),
            especialista = texto(datos["especialista"]),
            demandante = texto(datos["demandante"]),
            demandado = texto(datos["demandado"]),
            cliente = texto(datos["cliente"]),
            materia = texto(datos["materia"]),
            montoPetitorio = numero(datos["montoPetitorio"]),
            montoSentenciado = numero(datos["montoSentenciado"]),
            estadoProceso = estadoProceso,
            ultimoActo = ultimoActo,
            fechaUltimoActo = fecha(datos["fechaUltimoActo"]),
            actuacionPendiente = texto(datos["actuacionPendiente"]),
            faltaRealizar = booleano(datos["faltaRealizar"]),
            impulsoMau = texto(datos["impulsoMau"]),
            documentacion = texto(datos["documentacion"]),
            notas = ext.resto.ifEmpty { null },
            origen = "Cuadro de expedientes",
        ),
    )
}

/**
 * Carga del cuadro (§5.8): el cuadro principal aporta el código interno;
 * si el número coincide en el cuadro actualizado, sus campos prevalecen (supuesto 4).
 * Los números repetidos se fusionan uniendo sus códigos.
 */
fun importarCuadro(principal: List<FilaCuadro>, actualizado: List<FilaCuadro> = emptyList()): ResultadoImportacion {
    val descartadas = ArrayList<FilaDescartada>()
    val porNumero = LinkedHashMap<String, ExpedienteImportado>()
    val codigos = HashMap<String, List<String>>()

    principal.forEachIndexed { i, fila ->
        val (exp, crudo) = filaAExpediente(fila).let { it.exp to it.crudo }
        if (exp == null) {
            if (crudo.isNotEmpty()) descartadas.add(FilaDescartada(i + 2, "Número de expediente no reconocido", crudo))
            return@forEachIndexed
        }
        val previo = porNumero[exp.numero]
        if (exp.codigo != null) codigos[exp.numero] = (codigos[exp.numero] ?: emptyList()) + exp.codigo
        if (previo == null) porNumero[exp.numero] = exp
        else if (exp.notas != null && previo.notas?.contains(exp.notas) != true) {
            porNumero[exp.numero] = previo.copy(notas = listOfNotNull(previo.notas, exp.notas).filter { it.isNotEmpty() }.joinToString(" · "))
        }
    }

    val actualizadoPorNumero = LinkedHashMap<String, ExpedienteImportado>()
    for (fila in actualizado) {
        val exp = filaAExpediente(fila).exp
        if (exp != null) actualizadoPorNumero[exp.numero] = exp
    }

    val fusionados = ArrayList<NumeroFusionado>()
    val expedientes = ArrayList<ExpedienteImportado>()
    for ((num, base) in porNumero) {
        val cods = codigos[num] ?: emptyList()
        if (cods.size > 1) fusionados.add(NumeroFusionado(num, cods))
        val act = actualizadoPorNumero[num]
        var fusion = base
        if (act != null) {
            // Los campos con valor del cuadro actualizado prevalecen, salvo código, notas, impulso MAU y documentación
            fusion = fusion.copy(
                numero = act.numero,
                via = act.via,
                distrito = act.distrito ?: fusion.distrito,
                organo = act.organo ?: fusion.organo,
                especialista = act.especialista ?: fusion.especialista,
                demandante = act.demandante ?: fusion.demandante,
                demandado = act.demandado ?: fusion.demandado,
                cliente = act.cliente ?: fusion.cliente,
                materia = act.materia ?: fusion.materia,
                montoPetitorio = act.montoPetitorio ?: fusion.montoPetitorio,
                montoSentenciado = act.montoSentenciado ?: fusion.montoSentenciado,
                estadoProceso = act.estadoProceso ?: fusion.estadoProceso,
                ultimoActo = act.ultimoActo ?: fusion.ultimoActo,
                fechaUltimoActo = act.fechaUltimoActo ?: fusion.fechaUltimoActo,
                actuacionPendiente = act.actuacionPendiente ?: fusion.actuacionPendiente,
                faltaRealizar = act.faltaRealizar ?: fusion.faltaRealizar,
                ultimaRevisionCej = act.ultimaRevisionCej ?: fusion.ultimaRevisionCej,
                driveCarpetaId = act.driveCarpetaId ?: fusion.driveCarpetaId,
                origen = act.origen ?: fusion.origen,
                // Etapa y estado se derivan juntos del cuadro actualizado (no mezclar una etapa vieja con un estado nuevo)
                etapa = act.etapa,
                estado = act.estado,
            )
        }
        fusion = fusion.copy(codigo = if (cods.isNotEmpty()) cods.joinToString(" / ") else null)
        expedientes.add(fusion)
    }
    val soloEnActualizado = actualizadoPorNumero.values.filter { it.numero !in porNumero }
    return ResultadoImportacion(expedientes, fusionados, descartadas, soloEnActualizado)
}
