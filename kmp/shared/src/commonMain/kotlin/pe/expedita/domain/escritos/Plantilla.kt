package pe.expedita.domain.escritos

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.domain.shared.ESPACIO
import pe.expedita.domain.shared.cortar
import pe.expedita.domain.shared.oSiVacio

@Serializable
enum class CategoriaModelo {
    @SerialName("escrito") ESCRITO,
    @SerialName("jurisprudencia") JURISPRUDENCIA,
}

/** Modelo de escrito o ficha de jurisprudencia de la biblioteca del estudio (RF-37). */
@Serializable
data class ModeloEscrito(
    val id: Id = "",
    @SerialName("org_id") val orgId: Id = "",
    val titulo: String,
    val categoria: CategoriaModelo,
    val contenido: String,
    @SerialName("creado_por") val creadoPor: Id? = null,
    @SerialName("creado_en") val creadoEn: String = "",
    @SerialName("actualizado_en") val actualizadoEn: String = "",
)

/** Variables que se pueden usar en un modelo como {{nombre}}. */
enum class Variable(val clave: String, val descripcion: String) {
    NUMERO("numero", "Número de expediente"),
    CODIGO("codigo", "Código interno"),
    CLIENTE("cliente", "Cliente"),
    DEMANDANTE("demandante", "Demandante"),
    DEMANDADO("demandado", "Demandado"),
    MATERIA("materia", "Materia"),
    JUZGADO("juzgado", "Juzgado"),
    ESPECIALISTA("especialista", "Especialista legal"),
    ABOGADO("abogado", "Tu nombre"),
    ESTUDIO("estudio", "Nombre del estudio"),
    CIUDAD("ciudad", "Ciudad"),
    FECHA("fecha", "Fecha de hoy en letras");

    companion object {
        fun deClave(clave: String): Variable? = entries.firstOrNull { it.clave == clave }
    }
}

/** `VARIABLES` del TS: clave → descripción (mismo orden). */
val VARIABLES: Map<String, String> = Variable.entries.associate { it.clave to it.descripcion }

typealias DatosPlantilla = Map<Variable, String?>

private val MESES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)

/** 2026-11-05 → «5 de noviembre de 2026» */
fun fechaEnLetras(f: LocalDate): String = "${f.day} de ${MESES[f.month.ordinal]} de ${f.year}"

fun datosDeExpediente(
    exp: Expediente?,
    abogado: String? = null,
    estudio: String? = null,
    ciudad: String? = null,
    hoy: LocalDate,
): DatosPlantilla = mapOf(
    Variable.NUMERO to exp?.numero,
    Variable.CODIGO to exp?.codigo,
    Variable.CLIENTE to exp?.cliente.oSiVacio(exp?.demandante),
    Variable.DEMANDANTE to exp?.demandante,
    Variable.DEMANDADO to exp?.demandado,
    Variable.MATERIA to exp?.materia,
    Variable.JUZGADO to exp?.organo,
    Variable.ESPECIALISTA to exp?.especialista,
    Variable.ABOGADO to abogado,
    Variable.ESTUDIO to estudio,
    Variable.CIUDAD to ciudad.oSiVacio("Lima"),
    Variable.FECHA to fechaEnLetras(hoy),
)

private val MARCA = Regex("\\{\\{[$ESPACIO]*([a-záéíóúñ_]+)[$ESPACIO]*\\}\\}", RegexOption.IGNORE_CASE)

/**
 * Reemplaza {{variable}} por su valor. Lo que falta queda como [VARIABLE] para que se note
 * al revisar (la misma convención que usa el asistente de IA). Si la variable se escribe en
 * MAYÚSCULAS, el valor también sale en mayúsculas.
 */
fun rellenar(texto: String, datos: DatosPlantilla): String =
    MARCA.replace(texto) { m ->
        val nombre = m.groupValues[1]
        val v = Variable.deClave(nombre.lowercase())?.let { datos[it] }?.trim()
        if (v.isNullOrEmpty()) "[${nombre.uppercase()}]"
        // {{JUZGADO}} en mayúsculas → valor en mayúsculas (como se estila en el encabezado del escrito)
        else if (nombre == nombre.uppercase()) v.uppercase() else v
    }

private val RE_PENDIENTE = Regex("\\[([A-ZÁÉÍÓÚÑ°.$ESPACIO]{2,40})\\]")

/** Datos que quedaron sin completar: marcas [EN MAYÚSCULAS] que siguen en el texto. */
fun pendientes(texto: String): List<String> =
    RE_PENDIENTE.findAll(texto).map { it.groupValues[1].trim() }.distinct().toList()

private val RE_CARACTERES_ARCHIVO = Regex("[$ESPACIO]*[\\\\/:*?\"<>|]+[$ESPACIO]*")
private val RE_ESPACIOS = Regex("[$ESPACIO]+")

/** Nombre de archivo seguro: «Pedido de sentencia - LA-05.docx» */
fun nombreArchivo(titulo: String, codigo: String? = null, numero: String? = null): String {
    val base = listOf(titulo, codigo.oSiVacio(numero)).filter { !it.isNullOrEmpty() }.joinToString(" - ")
    val limpio = base.replace(RE_CARACTERES_ARCHIVO, " - ").replace(RE_ESPACIOS, " ").trim().cortar(0, 120)
    return "${limpio.ifEmpty { "Escrito" }}.docx"
}

fun nombreArchivo(titulo: String, exp: Expediente?): String = nombreArchivo(titulo, exp?.codigo, exp?.numero)
