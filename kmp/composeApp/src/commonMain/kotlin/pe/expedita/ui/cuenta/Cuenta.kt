package pe.expedita.ui.cuenta

import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.componentes.BotonPrimario
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.domain.Rol
import pe.expedita.infrastructure.almacenLocalPlataforma
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fase2b.CampoTexto

/** Clave local que recuerda que la persona ya definió su contraseña (alimenta la guía de primeros pasos). */
const val CLAVE_DEFINIDA = "expedita.clave-definida"

fun marcarClaveDefinida() {
    runCatching { almacenLocalPlataforma().escribir(CLAVE_DEFINIDA, "1") }
}

fun claveDefinida(): Boolean = runCatching { almacenLocalPlataforma().leer(CLAVE_DEFINIDA) == "1" }.getOrDefault(false)

/**
 * «Mi cuenta»: definir o cambiar la contraseña (Cuenta.tsx).
 *
 * @param recuperando `?recuperar=1`: se entró con el enlace de recuperación
 */
@Composable
fun PantallaCuenta(recuperando: Boolean = false) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var nueva by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    val m = d.sesion.miembro

    fun guardar() {
        if (nueva.length < 10) { error = "Usa al menos 10 caracteres."; return }
        if (nueva != repetir) { error = "Las contraseñas no coinciden."; return }
        error = null
        guardando = true
        alcance.launch {
            try {
                estudio.c.auth.cambiarClave(nueva)
                marcarClaveDefinida()
                nueva = ""
                repetir = ""
                avisar("Contraseña guardada. La próxima vez entra con «Usar mi contraseña».")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo guardar la contraseña."
            } finally {
                guardando = false
            }
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                EncabezadoPagina("Mi cuenta", "${m.nombre} · ${if (m.rol == Rol.ADMIN) "Administrador" else "Abogado"} · ${d.sesion.orgNombre}", ayuda = "cuenta")
                if (recuperando) {
                    Text(
                        "Crea tu nueva contraseña. Entraste con el enlace de recuperación; guárdala abajo para usarla desde ahora.",
                        Modifier.padding(bottom = 24.dp).widthIn(max = 560.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ExpeditaTema.colores.textoCuerpo,
                    )
                }
                Column(Modifier.widthIn(max = 560.dp)) {
                    Tarjeta {
                        Text("Contraseña", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            "Con una contraseña entras al instante, sin esperar el enlace por correo. Correo de acceso: ${m.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CampoTexto(nueva, { nueva = it }, "Nueva contraseña", clave = true, ayuda = "Al menos 10 caracteres. Mejor una frase que puedas recordar.")
                            CampoTexto(repetir, { repetir = it }, "Repite la contraseña", clave = true, error = error)
                            BotonPrimario(if (guardando) "Guardando…" else "Guardar contraseña", ::guardar, habilitado = !guardando)
                        }
                    }
                }
            }
        }
    }
}
