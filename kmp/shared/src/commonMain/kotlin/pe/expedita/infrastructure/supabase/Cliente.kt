package pe.expedita.infrastructure.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.CancellationException
import pe.expedita.application.ErrorDeNegocio

/** Datos para conectar con Supabase. Sin ellos la app corre en modo demo. Nada de esto se guarda en el código. */
class ConfigExpedita(
    val supabaseUrl: String? = null,
    val supabaseAnonKey: String? = null,
    /** Dirección a la que vuelven los enlaces de correo (magic link, recuperar clave). En web: el origen de la app. */
    val urlRedireccion: String? = null,
) {
    val supabaseConfigurado: Boolean get() = !supabaseUrl.isNullOrBlank() && !supabaseAnonKey.isNullOrBlank()
}

/** Cliente de Supabase compartido por todos los adaptadores (se crea la primera vez que se usa). */
class ClienteSupabase(val config: ConfigExpedita) {
    val cliente: SupabaseClient by lazy {
        if (!config.supabaseConfigurado) throw ErrorDeNegocio("Faltan la dirección y la clave pública de Supabase.")
        createSupabaseClient(config.supabaseUrl!!.trim(), config.supabaseAnonKey!!.trim()) {
            install(Auth)
            install(Postgrest)
            install(Realtime)
            install(Functions)
        }
    }
}

/** Ejecuta una llamada a Supabase y devuelve cualquier fallo como [ErrorDeNegocio] con mensaje en español. */
internal suspend fun <T> consulta(bloque: suspend () -> T): T =
    try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: ErrorDeNegocio) {
        throw e
    } catch (e: Throwable) {
        // En la web un corte de red llega como `Error`, no como `Exception`: sin atraparlo, la pantalla se congela
        throw ErrorDeNegocio(traducirError(e.message ?: "Error desconocido."))
    }

private val RE_SIN_CONEXION = Regex("fail(ed)? to (fetch|connect)|HTTP request to .+ failed|unable to resolve host|timeout|timed out", RegexOption.IGNORE_CASE)

internal fun traducirError(msg: String): String = when {
    RE_SIN_CONEXION.containsMatchIn(msg) -> "No hay conexión con el servidor. Revisa tu internet y vuelve a intentarlo."
    Regex("duplicate key.*numero", RegexOption.IGNORE_CASE).containsMatchIn(msg) -> "Ya existe un expediente con ese número."
    Regex("Invalid login credentials", RegexOption.IGNORE_CASE).containsMatchIn(msg) -> "Correo o contraseña incorrectos."
    Regex("row-level security", RegexOption.IGNORE_CASE).containsMatchIn(msg) -> "No tienes permiso para esta operación."
    Regex("JWT expired", RegexOption.IGNORE_CASE).containsMatchIn(msg) -> "Tu sesión expiró. Vuelve a iniciar sesión."
    else -> msg
}
