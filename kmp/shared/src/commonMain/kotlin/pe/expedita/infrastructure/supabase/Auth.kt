package pe.expedita.infrastructure.supabase

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pe.expedita.application.*
import pe.expedita.domain.Miembro

private val RE_DEBIL = Regex("weak|short|least", RegexOption.IGNORE_CASE)
private val RE_EXISTE = Regex("already registered|already exists", RegexOption.IGNORE_CASE)
private const val YA_TIENE_CUENTA = "Ese correo ya tiene cuenta. Entra con tu contraseña o pide un enlace por correo."
private const val CLAVE_DEBIL = "La contraseña es muy débil: usa al menos 10 caracteres."

/** Autenticación con correo y contraseña (la app web solo ofrece ese acceso) y enlace mágico opcional. */
internal class AuthSupabase(private val sb: ClienteSupabase) : AuthPort {
    private var sesion: Sesion? = null
    private val auth get() = sb.cliente.auth

    /** Organización activa; la usan los repositorios. */
    val orgId: () -> String = {
        sesion?.miembro?.orgId ?: throw ErrorDeNegocio("No hay sesión activa.")
    }

    private suspend fun usuarioActual() = try {
        auth.awaitInitialization()
        if (auth.currentSessionOrNull() == null) null else auth.retrieveUserForCurrentSession(updateSession = false)
    } catch (e: RestException) {
        // Solo el rechazo del servidor cierra la sesión; sin conexión no se sabe si sigue siendo válida
        if (e.statusCode in 400..499) null else throw e
    }

    override suspend fun sesionActual(): Sesion? = consulta {
        val user = usuarioActual()
        if (user == null) {
            sesion = null
            return@consulta null
        }
        sb.cliente.postgrest.rpc("aceptar_invitaciones")
        val fila = filasDe(
            sb.cliente.postgrest.from("miembros").select(Columns.raw("*, organizaciones(nombre)")) {
                filter { eq("user_id", user.id) }
                order("creado_en", Order.ASCENDING)
                limit(1)
            }.data,
        ).firstOrNull()
        if (fila == null) {
            sesion = null
            return@consulta null
        }
        val orgNombre = (fila["organizaciones"] as? JsonObject)?.texto("nombre") ?: ""
        sesion = Sesion(deFila(Miembro.serializer(), JsonObject(fila - "organizaciones")), orgNombre)
        sesion
    }

    /** Usuario autenticado que aún no pertenece a ningún estudio. */
    override suspend fun usuarioSinEstudio(): UsuarioSinEstudio? = consulta {
        val user = usuarioActual()
        if (user != null && sesion == null) UsuarioSinEstudio(user.email ?: "") else null
    }

    override suspend fun crearEstudio(nombreEstudio: String, nombreUsuario: String) = consulta {
        sb.cliente.postgrest.rpc(
            "crear_organizacion",
            buildJsonObject {
                put("p_nombre", nombreEstudio)
                put("p_nombre_usuario", nombreUsuario)
            },
        )
        Unit
    }

    override suspend fun iniciarSesion(email: String, password: String) = consulta {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    override suspend fun enviarEnlaceMagico(email: String) = consulta {
        auth.signInWith(OTP, redirectUrl = sb.config.urlRedireccion) { this.email = email }
    }

    override suspend fun registrar(email: String, password: String): Boolean {
        try {
            val user = auth.signUpWith(Email, redirectUrl = sb.config.urlRedireccion) {
                this.email = email
                this.password = password
            }
            // Con la confirmación por correo activada, Supabase no devuelve sesión (y oculta si el correo ya existía).
            if (auth.currentSessionOrNull() == null) {
                if (user != null && user.identities?.isEmpty() == true) throw ErrorDeNegocio(YA_TIENE_CUENTA)
                return false
            }
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: ErrorDeNegocio) {
            throw e
        } catch (e: Throwable) {
            val m = e.message ?: ""
            throw ErrorDeNegocio(
                when {
                    RE_EXISTE.containsMatchIn(m) -> YA_TIENE_CUENTA
                    RE_DEBIL.containsMatchIn(m) -> CLAVE_DEBIL
                    else -> traducirError(m)
                },
            )
        }
    }

    override suspend fun recuperarClave(email: String) = consulta {
        val base = sb.config.urlRedireccion?.trimEnd('/')
        auth.resetPasswordForEmail(email, redirectUrl = base?.let { "$it/cuenta?recuperar=1" })
    }

    override suspend fun cambiarClave(nueva: String) {
        try {
            auth.updateUser { password = nueva }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val m = e.message ?: ""
            throw ErrorDeNegocio(
                when {
                    RE_DEBIL.containsMatchIn(m) -> CLAVE_DEBIL
                    Regex("same", RegexOption.IGNORE_CASE).containsMatchIn(m) -> "La nueva contraseña debe ser distinta de la actual."
                    else -> traducirError(m)
                },
            )
        }
    }

    override suspend fun cerrarSesion() {
        consulta { auth.signOut() }
        sesion = null
    }

    override fun alCambiar(): Flow<Unit> = auth.sessionStatus.cambiosDePersona()
}

/**
 * Emite solo cuando entra, sale o cambia la persona, sin contar el estado inicial. Renovar el token o los datos
 * de la misma persona no cuenta: quien escucha vuelve a comprobar la sesión y se formaría un bucle de peticiones.
 */
internal fun Flow<SessionStatus>.cambiosDePersona(): Flow<Unit> =
    filter { it is SessionStatus.Authenticated || it is SessionStatus.NotAuthenticated }
        .map { if (it is SessionStatus.Authenticated) it.session.user?.id ?: "sin datos" else null }
        .distinctUntilChanged()
        .drop(1)
        .map { }
