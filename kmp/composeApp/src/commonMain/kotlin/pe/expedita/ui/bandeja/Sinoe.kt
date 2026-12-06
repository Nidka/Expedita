package pe.expedita.ui.bandeja

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import pe.expedita.application.casosuso.ResultadoSinoe
import pe.expedita.application.casosuso.importarAvisosSinoe
import pe.expedita.ui.EstudioEnVivo
import kotlin.time.Clock
import kotlin.time.Instant

private const val CADA_MS = 10 * 60_000L

/**
 * Revisión automática del Gmail del SINOE mientras la app está abierta (sinoe.tsx):
 * al entrar y cada 10 minutos. En la web se revisa también al pulsar «Revisar ahora».
 */
class SinoeEstado(private val estudio: EstudioEnVivo, private val avisar: (String) -> Unit) {
    var revisando by mutableStateOf(false)
        private set
    var ultima: Instant? by mutableStateOf(null)
        private set
    var ultimoResultado: ResultadoSinoe? by mutableStateOf(null)
        private set
    var error: String? by mutableStateOf(null)
        private set

    private fun credenciales(): Pair<String, String>? {
        val c = estudio.datos.value.config
        val url = c.gmailUrl
        val clave = c.gmailToken
        return if (!url.isNullOrEmpty() && !clave.isNullOrEmpty()) url to clave else null
    }

    val configurado: Boolean get() = credenciales() != null

    /** La primera revisión automática (al entrar) es silenciosa: basta la insignia del menú. */
    private var primeraAutomatica = true

    suspend fun revisar(manual: Boolean = false) {
        val (url, clave) = credenciales() ?: return
        if (revisando) return
        revisando = true
        try {
            val r = importarAvisosSinoe(estudio.c, estudio.c.gmail.mensajes(url, clave))
            ultimoResultado = r
            error = null
            val silenciosa = !manual && primeraAutomatica
            if (!manual) primeraAutomatica = false
            if (r.nuevas.isNotEmpty() && !silenciosa) {
                avisar(
                    (if (r.nuevas.size == 1) "Llegó 1 aviso del SINOE" else "Llegaron ${r.nuevas.size} avisos del SINOE") +
                        ". Ya están en la bandeja: define el plazo de cada uno.",
                )
            } else if (manual) {
                avisar("No hay avisos nuevos del SINOE")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val m = e.message ?: "No se pudo revisar el correo del SINOE."
            error = m
            if (manual) avisar(m)
        } finally {
            ultima = Clock.System.now()
            revisando = false
        }
    }

    /** Bucle de revisión: se lanza una vez por estudio (LaunchedEffect en el Shell). */
    suspend fun vigilar() {
        // Espera a que carguen las tablas para conocer la configuración
        while (estudio.datos.value.cargando) delay(300)
        while (true) {
            if (configurado) revisar()
            delay(CADA_MS)
        }
    }

    fun horaLima(i: Instant): String {
        val d = Instant.fromEpochMilliseconds(i.toEpochMilliseconds() - 5 * 3_600_000L).toLocalDateTime(TimeZone.UTC)
        return "${d.hour.toString().padStart(2, '0')}:${d.minute.toString().padStart(2, '0')}"
    }
}

val LocalSinoe = staticCompositionLocalOf<SinoeEstado?> { null }

