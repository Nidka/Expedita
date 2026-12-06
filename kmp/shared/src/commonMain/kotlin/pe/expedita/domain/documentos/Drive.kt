package pe.expedita.domain.documentos

import pe.expedita.domain.Expediente
import pe.expedita.domain.shared.cortar
import pe.expedita.domain.shared.quitarTildes

/** Archivo de Drive tal como lo informa el script del estudio (solo metadatos; el archivo sigue en Drive). */
data class ArchivoDrive(
    val id: String,
    val nombre: String,
    val tipo: String,
    val url: String,
    val actualizado: String,
    val tamano: Long? = null,
)

data class CarpetaDrive(
    val id: String,
    val nombre: String,
    val url: String,
    val actualizado: String,
    val archivos: List<ArchivoDrive> = emptyList(),
    val subcarpetas: List<CarpetaDrive> = emptyList(),
)

data class CatalogoDrive(
    val raiz: String,
    val generado: String,
    val carpetas: List<CarpetaDrive>,
)

private val VACIAS = setOf("de", "del", "la", "las", "los", "el", "y", "e", "sac", "sa", "saa", "eirl", "srl", "scrl", "cia", "ficticio")

private val RE_NO_ALFANUM = Regex("[^a-z0-9ñ]+")

/** «María  PÉREZ (ficticio)» → ['maria','perez'] */
fun tokensNombre(nombre: String): List<String> =
    quitarTildes(nombre)
        .lowercase()
        .replace(RE_NO_ALFANUM, " ")
        .split(" ")
        .filter { it.length > 1 && it !in VACIAS }

/**
 * Similitud entre dos nombres, de 0 a 1, sin importar el orden de las palabras
 * («Pérez María» = «María Pérez»). 1 si todas las palabras del más corto están en el otro.
 */
fun similitud(a: String, b: String): Double {
    val ta = tokensNombre(a).toSet()
    val tb = tokensNombre(b).toSet()
    if (ta.isEmpty() || tb.isEmpty()) return 0.0
    var comunes = 0
    for (t in ta) if (t in tb) comunes++
    val menor = minOf(ta.size, tb.size)
    // Si el nombre corto tiene una sola palabra, exigir igualdad total para evitar falsos positivos
    if (menor == 1) return if (ta.size == tb.size && comunes == 1) 1.0 else 0.0
    return comunes.toDouble() / menor
}

const val UMBRAL_SIMILITUD = 0.75

/** Carpeta de cliente que mejor corresponde al expediente (por cliente o, si no hay, por demandante). */
fun carpetaDeCliente(cliente: String?, demandante: String?, carpetas: List<CarpetaDrive>): CarpetaDrive? {
    val nombre = cliente?.takeIf { it.isNotEmpty() } ?: demandante?.takeIf { it.isNotEmpty() } ?: return null
    var mejor: CarpetaDrive? = null
    var puntaje = 0.0
    for (c in carpetas) {
        val s = similitud(nombre, c.nombre)
        if (s > puntaje) {
            puntaje = s
            mejor = c
        }
    }
    return if (puntaje >= UMBRAL_SIMILITUD) mejor else null
}

fun carpetaDeCliente(exp: Expediente, carpetas: List<CarpetaDrive>): CarpetaDrive? =
    carpetaDeCliente(exp.cliente, exp.demandante, carpetas)

/** `Number(s)` de JS para un tramo de dígitos del número de expediente (vacío = 0, no numérico = NaN). */
private fun numeroJs(s: String): String = if (s.isBlank()) "0" else s.trim().toLongOrNull()?.toString() ?: "NaN"

/** Si dentro de la carpeta del cliente hay una subcarpeta con el número del expediente, se usa esa. */
fun carpetaDeExpediente(numero: String, carpetaCliente: CarpetaDrive): CarpetaDrive {
    val clave = numero.cortar(0, 10) // «01234-2025»
    val corto = numeroJs(numero.cortar(0, 5)) + "-" + numero.cortar(6, 10) // «1234-2025»
    val sub = carpetaCliente.subcarpetas.firstOrNull { it.nombre.contains(clave) || it.nombre.contains(corto) }
    return sub ?: carpetaCliente
}

/** Busca una carpeta por id en todo el catálogo (para la asignación manual). */
fun buscarCarpeta(catalogo: CatalogoDrive, id: String): CarpetaDrive? {
    val pila = ArrayList(catalogo.carpetas)
    while (pila.isNotEmpty()) {
        val c = pila.removeAt(pila.lastIndex)
        if (c.id == id) return c
        pila.addAll(c.subcarpetas)
    }
    return null
}

data class ResultadoEmparejamiento(
    val porExpediente: Map<String, CarpetaDrive>,
    val sinCarpeta: List<Expediente>,
    val carpetasSinExpediente: List<CarpetaDrive>,
)

/** Empareja todos los expedientes; la asignación manual (driveCarpetaId) tiene prioridad. */
fun emparejar(expedientes: List<Expediente>, catalogo: CatalogoDrive): ResultadoEmparejamiento {
    val porExpediente = LinkedHashMap<String, CarpetaDrive>()
    val usadas = HashSet<String>()
    val sinCarpeta = ArrayList<Expediente>()
    for (e in expedientes) {
        val manual = e.driveCarpetaId?.takeIf { it.isNotEmpty() }?.let { buscarCarpeta(catalogo, it) }
        val cliente = manual ?: carpetaDeCliente(e, catalogo.carpetas)
        if (cliente == null) {
            sinCarpeta.add(e)
            continue
        }
        val final = manual ?: carpetaDeExpediente(e.numero, cliente)
        porExpediente[e.id] = final
        usadas.add(cliente.id)
        usadas.add(final.id)
    }
    return ResultadoEmparejamiento(
        porExpediente = porExpediente,
        sinCarpeta = sinCarpeta,
        carpetasSinExpediente = catalogo.carpetas.filter { it.id !in usadas },
    )
}
