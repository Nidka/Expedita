package pe.expedita.infrastructure

import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.flow.count
import kotlinx.coroutines.flow.flowOf
import pe.expedita.infrastructure.supabase.cambiosDePersona
import pe.expedita.testing.prueba
import kotlin.test.Test
import kotlin.test.assertEquals

class SesionSupabaseTest {
    private fun dentro(id: String, token: String) = SessionStatus.Authenticated(
        UserSession(accessToken = token, refreshToken = "r", expiresIn = 3600, tokenType = "bearer", user = UserInfo(aud = "authenticated", id = id)),
        SessionSource.Unknown,
    )

    @Test
    fun renovarLaSesionDeLaMismaPersonaNoAvisa() = prueba {
        val estados = flowOf(SessionStatus.Initializing, SessionStatus.NotAuthenticated(false), dentro("ana", "1"), dentro("ana", "2"), dentro("ana", "3"))
        assertEquals(1, estados.cambiosDePersona().count())
    }

    @Test
    fun avisaAlSalirYAlCambiarDePersona() = prueba {
        val estados = flowOf(SessionStatus.Initializing, dentro("ana", "1"), SessionStatus.NotAuthenticated(true), dentro("beto", "1"))
        assertEquals(2, estados.cambiosDePersona().count())
    }
}
