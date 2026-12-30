package pe.expedita.ui.acceso

import androidx.compose.foundation.layout.fillMaxHeight
import pe.expedita.ui.tema.fondoBandaTinta
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.CajaCampo
import pe.expedita.ui.componentes.EtiquetaCampo
import pe.expedita.ui.tema.ExpeditaTema
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.expedita.application.Contenedor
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
    val ancho = pe.expedita.ui.LocalClaseAncho.current
    val amplio = ancho == pe.expedita.ui.ClaseAncho.AMPLIO || ancho == pe.expedita.ui.ClaseAncho.MUY_AMPLIO
    androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().background(ExpeditaTema.colores.papel)) {
    if (amplio) {
        // Panel de tinta con ondas: la marca respira a la izquierda y el formulario queda tranquilo a la derecha.
        pe.expedita.ui.componentes.BandaOndas(
            ExpeditaTema.colores.fondoBandaTinta,
            Modifier.weight(0.9f).fillMaxHeight(),
        ) {
            pe.expedita.ui.tema.SuperficieTinta {
                Column(Modifier.fillMaxSize().padding(48.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    pe.expedita.ui.tema.LogotipoExpedita(tamaño = 28.dp)
                    Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Cada plazo, a tiempo.", style = MaterialTheme.typography.displaySmall.copy(fontFamily = ExpeditaTema.serif))
                        Text(
                            "Tus expedientes, audiencias y notificaciones del SINOE en un solo lugar, ordenados por lo que vence primero.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ExpeditaTema.colores.grafito,
                        )
                    }
                }
            }
        }
    }
    Column(Modifier.weight(1f).fillMaxHeight()) {
        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 360.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)) { contenido() }
        }
        Text(
            "Tus datos y los de tus clientes quedan solo en el espacio de tu estudio.\nExpedita · Procuración judicial · Perú",
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = ExpeditaTema.colores.grafito,
            textAlign = TextAlign.Center,
        )
    }
    }
}

@Composable
private fun Cabecera(titulo: String, texto: String? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        pe.expedita.ui.tema.LogotipoExpedita(Modifier.padding(bottom = 32.dp), tamaño = 32.dp)
        Text(titulo, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        if (texto != null) {
            Text(
                texto,
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = ExpeditaTema.colores.grafito,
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
    /** Recibe el cursor al aparecer. */
    enfocar: Boolean = false,
    /** Acción de la tecla Enter; sin ella, Enter pasa al campo siguiente. */
    alEnviar: (() -> Unit)? = null,
    extra: @Composable (() -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val foco = remember { FocusRequester() }
    if (enfocar) LaunchedEffect(Unit) { foco.requestFocus() }
    val estilo = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    EtiquetaCampo(etiqueta, modifier.fillMaxWidth(), error = error) {
        CajaCampo(error = error != null, enfocado = enfocado) {
            BasicTextField(
                valor,
                alCambiar,
                Modifier.weight(1f).focusRequester(foco),
                singleLine = true,
                textStyle = estilo,
                cursorBrush = SolidColor(ExpeditaTema.colores.sello),
                visualTransformation = if (clave && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (clave) KeyboardType.Password else teclado,
                    imeAction = if (alEnviar != null) ImeAction.Go else ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onGo = { alEnviar?.invoke() }),
                interactionSource = interaccion,
                decorationBox = { interno -> Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) { interno() } },
            )
            extra?.invoke()
        }
    }
}

@Composable
private fun BotonPrincipal(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier, habilitado: Boolean = true) {
    BotonPrimario(texto, alPulsar, modifier.fillMaxWidth(), habilitado = habilitado)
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
        if (cargando) return
        if (password.isEmpty()) { error = "Escribe tu contraseña."; return }
        ejecutar { c.auth.iniciarSesion(email.trim(), password); marcarClaveDefinida(); alEntrar() }
    }

    fun crear() {
        if (cargando) return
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
            Text(" · ", color = ExpeditaTema.colores.grafito)
            BotonTexto("Cambiar", ::volver)
        }
    }

    Marco {
        if (paso == Paso.ENVIADO) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Revisa tu correo", style = MaterialTheme.typography.headlineMedium)
                Text(
                    (if (motivoRecuperar) "Enviamos un enlace para crear una contraseña nueva a " else "Enviamos un enlace de acceso a ") + "$email. Ábrelo en este dispositivo.",
                    Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExpeditaTema.colores.grafito,
                    textAlign = TextAlign.Center,
                )
                Text("Si no lo ves en unos minutos, revisa la carpeta de spam.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito, textAlign = TextAlign.Center)
                BotonTexto(if (espera > 0) "Reenviar enlace en $espera s" else "Reenviar enlace", { if (motivoRecuperar) recuperar() else ejecutar { c.auth.enviarEnlaceMagico(email.trim()); espera = 60 } }, modifier = Modifier.padding(top = 24.dp), habilitado = espera <= 0 && !cargando)
                BotonTexto("Usar otro correo", ::volver)
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            return@Marco
        }

        Cabecera("Inicia sesión en Expedita", if (paso == Paso.CORREO) "Usa el correo con el que te invitaron al estudio." else null)

        when (paso) {
            Paso.CORREO -> {
                Campo(email, { email = it; error = null }, "Correo electrónico", error = error, teclado = KeyboardType.Email, enfocar = true, alEnviar = ::continuarCorreo)
                BotonPrincipal("Continuar", ::continuarCorreo, Modifier.padding(top = 16.dp))
                Text(
                    "¿No tienes acceso? Pide a quien administra tu estudio que te invite desde Ajustes → Equipo.",
                    Modifier.padding(top = 32.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = ExpeditaTema.colores.grafito,
                    textAlign = TextAlign.Center,
                )
                BotonTexto("Aviso de privacidad", alVerPrivacidad, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            Paso.METODO -> {
                correoElegido()
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotonPrincipal("Entrar con mi contraseña", { error = null; paso = Paso.CLAVE })
                    BotonContorno("Primera vez: crear mi contraseña", { error = null; paso = Paso.CREAR }, Modifier.fillMaxWidth())
                }
            }
            Paso.CLAVE -> {
                correoElegido()
                Campo(password, { password = it; error = null }, "Contraseña", clave = true, visible = verClave, error = error, enfocar = true, alEnviar = ::entrar, extra = {
                    IconButton({ verClave = !verClave }) {
                        Icon(if (verClave) Iconos.OjoCerrado else Iconos.Ojo, contentDescription = if (verClave) "Ocultar contraseña" else "Mostrar contraseña")
                    }
                })
                BotonPrincipal(if (cargando) "Entrando…" else "Entrar", ::entrar, Modifier.padding(top = 16.dp), habilitado = !cargando)
                Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BotonTexto(if (cargando) "Enviando…" else "¿Olvidaste tu contraseña?", ::recuperar)
                    BotonTexto("Otras formas de entrar", { error = null; paso = Paso.METODO })
                }
            }
            Paso.CREAR -> {
                correoElegido()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(password, { password = it; error = null }, "Crea una contraseña", clave = true, enfocar = true)
                    Campo(repetir, { repetir = it; error = null }, "Repítela", clave = true, error = error, alEnviar = ::crear)
                }
                Text("Al menos 10 caracteres. Mejor una frase que puedas recordar.", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
                BotonPrincipal(if (cargando) "Creando cuenta…" else "Crear cuenta y entrar", ::crear, habilitado = !cargando)
                BotonTexto("Ya tengo contraseña", { error = null; paso = Paso.METODO }, modifier = Modifier.align(Alignment.CenterHorizontally))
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

    fun crear() {
        if (cargando) return
        if (estudio.isBlank() || nombre.isBlank()) { error = "Completa el nombre del estudio y el tuyo."; return }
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
    }

    Marco {
        Cabecera("Crea tu estudio", "$email aún no pertenece a ningún estudio. Si eres la primera persona, créalo y serás su administradora.")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Campo(estudio, { estudio = it }, "Nombre del estudio", enfocar = true)
            Campo(nombre, { nombre = it }, "Tu nombre", error = error, alEnviar = ::crear)
            BotonPrincipal(if (cargando) "Creando…" else "Crear estudio", ::crear, habilitado = !cargando)
        }
        BotonTexto("Usar otra cuenta", alCambiarCuenta, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp))
    }
}
