package pe.expedita.ui.acceso

import pe.expedita.ui.cuenta.marcarClaveDefinida
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.expedita.application.Contenedor
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.tema.Iconos

private enum class Paso { CORREO, METODO, CLAVE, CREAR, ENVIADO }

private val CORREO_VALIDO = Regex("^\\S+@\\S+\\.\\S+$")

private fun mensaje(e: Exception): String {
    val m = e.message ?: "No se pudo completar la operación."
    return if (Regex("rate limit|too many", RegexOption.IGNORE_CASE).containsMatchIn(m)) {
        "Se enviaron demasiados correos. Espera unos minutos e inténtalo de nuevo."
    } else m
}

@Composable
private fun Marco(contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 360.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)) { contenido() }
        }
        Text(
            "Tus datos y los de tus clientes quedan solo en el espacio de tu estudio.\nExpedita · Procuración judicial · Perú",
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Cabecera(titulo: String, texto: String? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.padding(bottom = 32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Michi(Pose.SENTADO, Modifier.size(32.dp))
            Text("Expedita", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
        Text(titulo, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
        if (texto != null) {
            Text(
                texto,
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Campo(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    clave: Boolean = false,
    visible: Boolean = false,
    error: String? = null,
    teclado: KeyboardType = KeyboardType.Text,
    extra: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        valor,
        alCambiar,
        modifier.fillMaxWidth(),
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (clave && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (clave) KeyboardType.Password else teclado),
        trailingIcon = extra,
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
private fun BotonPrincipal(texto: String, alPulsar: () -> Unit, habilitado: Boolean = true) {
    Button(alPulsar, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = habilitado, shape = MaterialTheme.shapes.medium) { Text(texto) }
}

/** Acceso con correo y contraseña (Acceso.tsx). En modo demo no se muestra: la sesión demo entra directo. */
@Composable
fun PantallaAcceso(c: Contenedor, alEntrar: () -> Unit, alVerPrivacidad: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var paso by remember { mutableStateOf(Paso.CORREO) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var verClave by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var espera by remember { mutableStateOf(0) }
    var motivoRecuperar by remember { mutableStateOf(false) }

    LaunchedEffect(espera) {
        if (espera > 0) {
            delay(1000)
            espera -= 1
        }
    }

    fun ejecutar(bloque: suspend () -> Unit) {
        cargando = true
        error = null
        scope.launch {
            try {
                bloque()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = mensaje(e)
            } finally {
                cargando = false
            }
        }
    }

    fun volver() {
        paso = Paso.CORREO
        password = ""
        repetir = ""
        error = null
    }

    fun continuarCorreo() {
        if (!CORREO_VALIDO.matches(email.trim())) { error = "Escribe un correo válido."; return }
        error = null
        paso = Paso.METODO
    }

    fun recuperar() = ejecutar {
        c.auth.recuperarClave(email.trim())
        motivoRecuperar = true
        paso = Paso.ENVIADO
        espera = 60
    }

    fun entrar() {
        if (password.isEmpty()) { error = "Escribe tu contraseña."; return }
        ejecutar { c.auth.iniciarSesion(email.trim(), password); marcarClaveDefinida(); alEntrar() }
    }

    fun crear() {
        if (password.length < 10) { error = "Usa al menos 10 caracteres."; return }
        if (password != repetir) { error = "Las contraseñas no coinciden."; return }
        ejecutar {
            val conSesion = c.auth.registrar(email.trim(), password)
            if (conSesion) { marcarClaveDefinida(); alEntrar() } else { motivoRecuperar = false; paso = Paso.ENVIADO; espera = 60 }
        }
    }

    val correoElegido: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(email, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, modifier = Modifier.weight(1f, fill = false))
            Text(" · ", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(::volver) { Text("Cambiar") }
        }
    }

    Marco {
        if (paso == Paso.ENVIADO) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Revisa tu correo", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    (if (motivoRecuperar) "Enviamos un enlace para crear una contraseña nueva a " else "Enviamos un enlace de acceso a ") + "$email. Ábrelo en este dispositivo.",
                    Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text("Si no lo ves en unos minutos, revisa la carpeta de spam.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                TextButton(
                    { if (motivoRecuperar) recuperar() else ejecutar { c.auth.enviarEnlaceMagico(email.trim()); espera = 60 } },
                    Modifier.padding(top = 24.dp),
                    enabled = espera <= 0 && !cargando,
                ) { Text(if (espera > 0) "Reenviar enlace en $espera s" else "Reenviar enlace") }
                TextButton(::volver) { Text("Usar otro correo") }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            return@Marco
        }

        Cabecera("Inicia sesión en Expedita", if (paso == Paso.CORREO) "Usa el correo con el que te invitaron al estudio." else null)

        when (paso) {
            Paso.CORREO -> {
                Campo(email, { email = it; error = null }, "Correo electrónico", error = error, teclado = KeyboardType.Email)
                BotonPrincipal("Continuar", ::continuarCorreo)
                Text(
                    "¿No tienes acceso? Pide a quien administra tu estudio que te invite desde Ajustes → Equipo.",
                    Modifier.padding(top = 32.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                TextButton(alVerPrivacidad, Modifier.align(Alignment.CenterHorizontally)) { Text("Aviso de privacidad") }
            }
            Paso.METODO -> {
                correoElegido()
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotonPrincipal("Entrar con mi contraseña", { error = null; paso = Paso.CLAVE })
                    OutlinedButton({ error = null; paso = Paso.CREAR }, Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium) {
                        Text("Primera vez: crear mi contraseña")
                    }
                }
            }
            Paso.CLAVE -> {
                correoElegido()
                Campo(password, { password = it; error = null }, "Contraseña", clave = true, visible = verClave, error = error, extra = {
                    IconButton({ verClave = !verClave }) {
                        Icon(if (verClave) Iconos.OjoCerrado else Iconos.Ojo, contentDescription = if (verClave) "Ocultar contraseña" else "Mostrar contraseña")
                    }
                })
                BotonPrincipal(if (cargando) "Entrando…" else "Entrar", ::entrar, habilitado = !cargando)
                Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(::recuperar) { Text(if (cargando) "Enviando…" else "¿Olvidaste tu contraseña?") }
                    TextButton({ error = null; paso = Paso.METODO }) { Text("Otras formas de entrar") }
                }
            }
            Paso.CREAR -> {
                correoElegido()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(password, { password = it; error = null }, "Crea una contraseña", clave = true)
                    Campo(repetir, { repetir = it; error = null }, "Repítela", clave = true, error = error)
                }
                Text("Al menos 10 caracteres. Mejor una frase que puedas recordar.", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BotonPrincipal(if (cargando) "Creando cuenta…" else "Crear cuenta y entrar", ::crear, habilitado = !cargando)
                TextButton({ error = null; paso = Paso.METODO }, Modifier.align(Alignment.CenterHorizontally)) { Text("Ya tengo contraseña") }
            }
            Paso.ENVIADO -> Unit
        }
    }
}

/** El usuario existe pero aún no pertenece a ningún estudio (CrearEstudio de Acceso.tsx). */
@Composable
fun PantallaCrearEstudio(c: Contenedor, email: String, alCrear: () -> Unit, alCambiarCuenta: () -> Unit) {
    val scope = rememberCoroutineScope()
    var estudio by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Marco {
        Cabecera("Crea tu estudio", "$email aún no pertenece a ningún estudio. Si eres la primera persona, créalo y serás su administradora.")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Campo(estudio, { estudio = it }, "Nombre del estudio")
            Campo(nombre, { nombre = it }, "Tu nombre", error = error)
            BotonPrincipal(if (cargando) "Creando…" else "Crear estudio", {
                if (estudio.isBlank() || nombre.isBlank()) { error = "Completa el nombre del estudio y el tuyo."; return@BotonPrincipal }
                cargando = true
                error = null
                scope.launch {
                    try {
                        c.auth.crearEstudio(estudio.trim(), nombre.trim())
                        alCrear()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = e.message
                    } finally {
                        cargando = false
                    }
                }
            }, habilitado = !cargando)
        }
        TextButton(alCambiarCuenta, Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp)) { Text("Usar otra cuenta") }
    }
}
