package pe.expedita.ui

import kotlinx.serialization.Serializable

/** Rutas con tipo (navigation-compose). Equivalen a las rutas de react-router de la app web. */
@Serializable data object RutaHoy

/** `/agenda?suscribir=1` abre el diálogo «Ver en mi calendario». */
@Serializable data class RutaAgenda(val suscribir: Boolean = false)

/** `/expedientes?nuevo=1` abre el formulario de nuevo expediente. */
@Serializable data class RutaExpedientes(val nuevo: Boolean = false)

@Serializable data class RutaFicha(val id: String)

/** `/registrar?exp=…&notificacion=…&tipo=…` */
@Serializable data class RutaRegistrar(
    val expedienteId: String? = null,
    val notificacionId: String? = null,
    val tipo: String? = null,
)

/** Bandeja de notificaciones; `nueva` abre el formulario de «Nueva notificación». */
@Serializable data class RutaBandeja(val nueva: Boolean = false)

@Serializable data object RutaRonda

@Serializable data object RutaVisitas

@Serializable data object RutaCalculadora

/** `/escritos?membrete=1`; [texto] y [expedienteId] llegan del Asistente o de la ficha. */
@Serializable data class RutaEscritos(
    val expedienteId: String? = null,
    val texto: String? = null,
    val membrete: Boolean = false,
)

@Serializable data object RutaPanel

@Serializable data object RutaReportes

@Serializable data object RutaAsistente

/** `/ajustes?pestana=sinoe` */
@Serializable data class RutaAjustes(val pestana: String? = null)

/** `/cuenta` (con `recuperar=1` al volver del enlace de recuperación de contraseña). */
@Serializable data class RutaCuenta(val recuperando: Boolean = false)

/** `/ayuda#plazos` */
@Serializable data class RutaAyuda(val tema: String? = null)

@Serializable data object RutaPrimerosPasos

/** Aviso de privacidad: pública (también se abre sin sesión desde `/privacidad`). */
@Serializable data object RutaPrivacidad

/**
 * Traduce una dirección de la web («/ajustes?pestana=sinoe», «/ayuda#plazos», «/expedientes/<id>») a la ruta tipada,
 * o null si no existe. Las pantallas de la fase 2B navegan con estas direcciones.
 */
fun rutaDesdePath(path: String): Any? {
    val sinHash = path.substringBefore('#')
    val hash = path.substringAfter('#', "").ifEmpty { null }
    val base = sinHash.substringBefore('?').trimEnd('/').ifEmpty { "/" }
    val params = sinHash.substringAfter('?', "").split('&').filter { it.contains('=') }
        .associate { it.substringBefore('=') to it.substringAfter('=') }
    return when {
        base == "/" -> RutaHoy
        base == "/bandeja" -> RutaBandeja(nueva = params["nueva"] == "1")
        base == "/agenda" -> RutaAgenda(params["suscribir"] == "1")
        base == "/visitas" -> RutaVisitas
        base == "/ronda" -> RutaRonda
        base == "/expedientes" -> RutaExpedientes(params["nuevo"] == "1")
        base.startsWith("/expedientes/") -> RutaFicha(base.removePrefix("/expedientes/"))
        base == "/registrar" -> RutaRegistrar(params["exp"], params["notificacion"], params["tipo"])
        base == "/escritos" -> RutaEscritos(params["exp"], membrete = params["membrete"] == "1")
        base == "/calculadora" -> RutaCalculadora
        base == "/panel" -> RutaPanel
        base == "/reportes" -> RutaReportes
        base == "/asistente" -> RutaAsistente
        base == "/ajustes" -> RutaAjustes(params["pestana"])
        base == "/cuenta" -> RutaCuenta(params["recuperar"] == "1")
        base == "/ayuda" -> RutaAyuda(hash)
        base == "/primeros-pasos" -> RutaPrimerosPasos
        base == "/privacidad" -> RutaPrivacidad
        else -> null
    }
}

/** Rutas públicas (sin sesión): el avance para clientes y la privacidad. */
sealed interface RutaPublica {
    data class Avance(val token: String) : RutaPublica

    data object Privacidad : RutaPublica
}

private val TOKEN_AVANCE = Regex("""^/avance/([\w-]{40,})/?$""")

/** Interpreta la dirección con la que se abrió la app (solo la web la conoce). */
fun rutaPublicaDesdePath(path: String): RutaPublica? {
    val p = path.substringBefore('?').substringBefore('#')
    TOKEN_AVANCE.find(p)?.let { return RutaPublica.Avance(it.groupValues[1]) }
    if (Regex("^/privacidad/?$").matches(p)) return RutaPublica.Privacidad
    return null
}
