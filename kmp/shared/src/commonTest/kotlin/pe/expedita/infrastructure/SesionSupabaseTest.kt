package pe.expedita.infrastructure

import pe.expedita.testing.ejecutar
import pe.expedita.infrastructure.supabase.consulta
import pe.expedita.application.ErrorDeNegocio
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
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

    /** En la web la librería de red lanza `Error("Fail to fetch")`: no debe escaparse de la app */
    @Test
    fun unCorteDeRedLlegaComoErrorDeNegocio() {
        val e = assertFailsWith<ErrorDeNegocio> { ejecutar { consulta { throw Error("Fail to fetch") } } }
        assertTrue("No hay conexión" in e.message.orEmpty())
    }
}
