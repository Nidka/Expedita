package pe.expedita

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.infrastructure.crearContenedor
import pe.expedita.infrastructure.supabase.ConfigExpedita
import pe.expedita.ui.EstadoSesion
import pe.expedita.ui.LocalSesionApp
import pe.expedita.ui.SesionApp
import pe.expedita.ui.Shell
import androidx.compose.material3.TextButton
import pe.expedita.ui.RutaPublica
import pe.expedita.ui.avance.PantallaAvance
import pe.expedita.ui.plataforma.rutaInicial
import pe.expedita.ui.privacidad.PantallaPrivacidad
import pe.expedita.ui.rutaPublicaDesdePath
import pe.expedita.ui.rutaDesdePath
import pe.expedita.ui.acceso.PantallaAcceso
import pe.expedita.ui.acceso.PantallaCrearEstudio
import pe.expedita.ui.componentes.Cargando
import pe.expedita.ui.tema.TemaExpedita
import pe.expedita.ui.tema.TemaElegido
import pe.expedita.ui.tema.PreferenciasAccesibilidad
import pe.expedita.ui.tema.LocalPreferenciasAccesibilidad
import pe.expedita.ui.tema.LocalCambiarPreferencias
import pe.expedita.ui.tema.cargarPreferenciasAccesibilidad
import pe.expedita.ui.tema.guardarPreferenciasAccesibilidad

/**
 * Raíz de la app. La conexión a Supabase viene de [BuildConfig] (generado en compilación);
 * sin ella, la app corre en modo demo con datos ficticios en memoria.
 *
 * @param urlRedireccion adonde vuelven los enlaces de correo (en web: `window.location.origin`).
 */
@Composable
fun App(urlRedireccion: String? = null) {
    // Se lee antes de crear el cliente de Supabase, que limpia la dirección tras importar la sesión del enlace.
    remember { rutaDeArranque }
    var prefs by remember { mutableStateOf(cargarPreferenciasAccesibilidad()) }
    val cambiarPrefs = remember { { nuevas: PreferenciasAccesibilidad -> prefs = nuevas; guardarPreferenciasAccesibilidad(nuevas) } }
    val sistemaOscuro = androidx.compose.foundation.isSystemInDarkTheme()
    val oscuro = when (prefs.tema) {
        TemaElegido.CLARO -> false
        TemaElegido.OSCURO -> true
        TemaElegido.SISTEMA -> sistemaOscuro
    }
    CompositionLocalProvider(LocalPreferenciasAccesibilidad provides prefs, LocalCambiarPreferencias provides cambiarPrefs) {
    TemaExpedita(oscuro) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val alcance = rememberCoroutineScope()
            var sesionApp by remember { mutableStateOf<SesionApp?>(null) }
            var fallo by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                try {
                    val config = ConfigExpedita(
                        supabaseUrl = BuildConfig.SUPABASE_URL.ifBlank { null },
                        supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY.ifBlank { null },
                        urlRedireccion = urlRedireccion,
                    )
                    val contenedor = crearContenedor(config)
                    sesionApp = SesionApp(contenedor, alcance, demo = !config.supabaseConfigurado)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    fallo = e.message ?: "No se pudo abrir Expedita."
                }
            }

            val s = sesionApp
            when {
                fallo != null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No se pudo abrir Expedita", style = MaterialTheme.typography.titleMedium)
                    Text(fallo!!, color = MaterialTheme.colorScheme.error)
                }
                s == null -> Cargando()
                else -> CompositionLocalProvider(LocalSesionApp provides s, pe.expedita.ui.LocalAlternarTema provides { cambiarPrefs(prefs.copy(tema = if (oscuro) TemaElegido.CLARO else TemaElegido.OSCURO)) }) { Raiz(s) }
            }
        }
    }
    }
}

@Composable
private fun Raiz(s: SesionApp) {
    val estado by s.estado.collectAsState()
    // Rutas públicas: se resuelven antes del inicio de sesión (el enlace de avance del cliente no pide cuenta).
    var publica by remember { mutableStateOf(rutaPublicaDesdePath(rutaDeArranque)) }
    when (val p = publica) {
        is RutaPublica.Avance -> return PantallaAvance(s.c, p.token)
        RutaPublica.Privacidad -> return Column(Modifier.fillMaxSize()) {
            TextButton({ publica = null }, Modifier.padding(start = 8.dp, top = 8.dp)) { Text("Volver a Expedita") }
            PantallaPrivacidad()
        }
        null -> Unit
    }
    when (val e = estado) {
        EstadoSesion.Cargando -> Cargando()
        EstadoSesion.Anonimo -> PantallaAcceso(s.c, alEntrar = s::comprobar, alVerPrivacidad = { publica = RutaPublica.Privacidad })
        is EstadoSesion.SinEstudio -> PantallaCrearEstudio(s.c, e.email, alCrear = s::comprobar, alCambiarCuenta = s::cerrarSesion)
        is EstadoSesion.Dentro -> {
            val sinDatos by e.estudio.sinDatos.collectAsState()
            if (sinDatos) SinDatos(e.estudio) else Shell(e.estudio)
        }
    }
}

/** Falló la primera carga: se dice con claridad en vez de mostrar el estudio vacío (SinDatos.tsx). */
@Composable
private fun SinDatos(estudio: pe.expedita.ui.EstudioEnVivo) {
    val alcance = rememberCoroutineScope()
    var probando by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No pudimos cargar tus datos", style = MaterialTheme.typography.headlineMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            "Puede ser tu conexión o el servidor. Tus datos no se han borrado. Mientras tanto, revisa tus plazos por otro medio.",
            Modifier.widthIn(max = 420.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        pe.expedita.ui.componentes.BotonPrimario(if (probando) "Reintentando…" else "Reintentar", {
            probando = true
            alcance.launch {
                try {
                    estudio.recargar(null)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    probando = false
                }
            }
        }, habilitado = !probando)
    }
}

/** Dirección con la que se abrió la app (ruta + consulta + hash en web), leída una sola vez. */
internal val rutaDeArranque: String by lazy { rutaInicial() }

private var arranqueConsumido = false

/** Ruta tipada a la que llevar a la persona al entrar, una sola vez por arranque (p. ej. `/cuenta?recuperar=1` tras el enlace de recuperación). */
internal fun rutaDeArranquePendiente(): Any? {
    if (arranqueConsumido) return null
    arranqueConsumido = true
    return rutaDesdePath(rutaDeArranque)?.takeIf { it != pe.expedita.ui.RutaHoy && it != pe.expedita.ui.RutaPrivacidad }
}
