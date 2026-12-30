package pe.expedita.ui.ajustes

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import pe.expedita.application.Cambios
import pe.expedita.application.Contenedor
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.documentos.CatalogoDrive
import pe.expedita.domain.documentos.ResultadoEmparejamiento
import pe.expedita.domain.documentos.emparejar
import pe.expedita.domain.notificaciones.extraerDeCorreo
import pe.expedita.recursos.Res
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fase2b.CampoTexto
import pe.expedita.ui.fase2b.ListaNumerada
import pe.expedita.ui.fase2b.TituloTarjeta
import pe.expedita.ui.fase2b.rememberCopiar
import pe.expedita.ui.plataforma.origenApp

/** Avisos del SINOE y recordatorio diario: un solo script para los dos. */
private const val SCRIPT_CORREO = "expedita-correo.gs"
private const val URL_SCRIPTS = "https://script.google.com/home/projects/create"

@OptIn(ExperimentalResourceApi::class)
private suspend fun leerScript(nombre: String): String = Res.readBytes("files/$nombre").decodeToString()

/** Script con los datos del estudio ya puestos: quien lo instala no tiene que copiar nada más. */
private suspend fun scriptDelEstudio(c: Contenedor, nombre: String): String {
    val d = c.config.datosIntegracion()
    return leerScript(nombre)
        .replace("__SUPABASE_URL__", d.supabaseUrl)
        .replace("__CLAVE_PUBLICA__", d.clavePublica)
        .replace("__CLAVE_ESTUDIO__", d.claveEstudio)
        .replace("__APP_URL__", origenApp())
}

/** Ajustes → Recordatorio: correo diario de lo urgente (RF-42), enviado por un script de Google del estudio. */
@Composable
internal fun PestanaRecordatorio() {
    val estudio = LocalEstudio.current
    val avisar = LocalAvisar.current
    val copiar = rememberCopiar()
    val uri = LocalUriHandler.current
    val alcance = rememberCoroutineScope()
    var copiando by remember { mutableStateOf(false) }

    fun copiarScript() {
        copiando = true
        alcance.launch {
            try {
                copiar(scriptDelEstudio(estudio.c, SCRIPT_CORREO))
                avisar("Script copiado con los datos del estudio. Pégalo en script.google.com y ejecuta «activar».")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo copiar el script.")
            } finally {
                copiando = false
            }
        }
    }

    PanelesAjustes(
        {
            Tarjeta {
                TituloTarjeta(
                    "Recordatorio diario por correo",
                    "De lunes a viernes a las 8:00 (hora de Lima) llega a todo el equipo un correo con lo vencido, lo que vence en los próximos 7 días y las audiencias de los próximos 3 días. Si no hay nada pendiente, no se envía. Es el mismo script de Ajustes → SINOE: si ya lo activaste, no tienes que hacer nada más.",
                )
                BotonContorno(if (copiando) "Preparando…" else "Copiar script", ::copiarScript, habilitado = !copiando)
                ListaNumerada(
                    listOf(
                        "Pulsa «Copiar script» (ya incluye los datos del estudio).",
                        "Con el Gmail del estudio entra a script.google.com, crea un proyecto nuevo, pega el script y guarda.",
                        "Elige la función **activar**, pulsa **Ejecutar** y autoriza. Quedan activos el recordatorio y los avisos del SINOE.",
                        "Para probarlo al momento, ejecuta **enviarAhora**: llega el correo a todo el equipo.",
                    ),
                )
                BotonTexto("Abrir script.google.com", { uri.openUri(URL_SCRIPTS) })
                Text(
                    "El script lleva la clave secreta del estudio: no lo compartas fuera del estudio. Para quitar solo el recordatorio, pon RECORDATORIO_DIARIO = false y ejecuta activar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pe.expedita.ui.tema.ExpeditaTema.colores.advertenciaTexto,
                )
            }
        },
        {
            Tarjeta {
                TituloTarjeta("Quién lo recibe", "Todas las personas del equipo (Ajustes → Equipo), en el correo con el que entran a Expedita.")
            }
        },
    )
}

/** Ajustes → SINOE: conexión con el Gmail que recibe los avisos de notificación. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PestanaSinoe() {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val copiar = rememberCopiar()
    val uri = LocalUriHandler.current
    val alcance = rememberCoroutineScope()
    val cfg = d.config
    var url by remember { mutableStateOf(cfg.gmailUrl?.takeIf { it != "demo" } ?: "") }
    var clave by remember { mutableStateOf(cfg.gmailToken?.takeIf { it != "demo" } ?: "") }
    var probando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var prueba by remember { mutableStateOf<Triple<Int, Int, List<String>>?>(null) }

    fun copiarScript() {
        alcance.launch {
            try {
                copiar(scriptDelEstudio(estudio.c, SCRIPT_CORREO))
                avisar("Script copiado con los datos del estudio. Pégalo en script.google.com y ejecuta «activar».")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo copiar el script.")
            }
        }
    }

    fun guardarYProbar() {
        error = null
        prueba = null
        probando = true
        alcance.launch {
            try {
                val mensajes = estudio.c.gmail.mensajes(url.trim(), clave.trim())
                estudio.c.config.guardar(Cambios<ConfigOrg>().fijar("gmail_url", url.trim()).fijar("gmail_token", clave.trim()))
                val conNumero = mensajes.count { extraerDeCorreo("${it.asunto}\n${it.texto}").numero != null }
                prueba = Triple(mensajes.size, conNumero, mensajes.take(5).map { it.asunto })
                avisar("Correo del SINOE conectado. ${mensajes.size} avisos de los últimos 15 días; se registrarán solos en la bandeja.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo conectar."
            } finally {
                probando = false
            }
        }
    }

    var revisado by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        // Al volver de script.google.com la hora aparece sola
        while (true) {
            try {
                revisado = estudio.c.config.ultimaRevisionSinoe()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            delay(20_000)
        }
    }

    val conectado = !cfg.gmailUrl.isNullOrEmpty() && !cfg.gmailToken.isNullOrEmpty() && cfg.gmailUrl != "demo"

    PanelesAjustes(
        {
            Tarjeta {
                TituloTarjeta(
                    "Avisos del SINOE desde Gmail",
                    "Google revisa el correo cada 5 minutos, aunque Expedita esté cerrada. Cada aviso entra a Notificaciones con su expediente y el equipo recibe un correo. El mismo script envía el recordatorio diario. No se guarda ninguna contraseña del SINOE.",
                )
                BotonContorno("Copiar script", ::copiarScript)
                ListaNumerada(
                    listOf(
                        "Pulsa «Copiar script» (ya incluye los datos del estudio).",
                        "Con el Gmail que recibe los avisos entra a script.google.com, crea un proyecto nuevo, pega el script y guarda.",
                        "Elige la función **activar**, pulsa **Ejecutar** y autoriza. Se hace una sola vez.",
                    ),
                )
                BotonTexto("Abrir script.google.com", { uri.openUri(URL_SCRIPTS) })
                Text(
                    "El script lleva la clave secreta del estudio: no lo compartas. Para dejar de usarlo, ejecuta desactivar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pe.expedita.ui.tema.ExpeditaTema.colores.advertenciaTexto,
                )
            }
        },
        {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Tarjeta {
                    TituloTarjeta(
                        "Estado",
                        revisado?.let { "Activado. Última revisión del correo: ${horaLima(it)}" }
                            ?: "Aún no se ha activado. Cuando ejecutes «activar», aquí verás la hora de la última revisión.",
                    )
                    Text(
                        "El correo del SINOE es solo un aviso y puede no llegar: entra también a la casilla con regularidad.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Instalaciones anteriores, por URL: siguen funcionando mientras la app esté abierta
                if (conectado) Tarjeta {
                    TituloTarjeta("Conexión anterior", "Sigue funcionando solo con Expedita abierta. Con el script nuevo ya no hace falta.")
                    CampoTexto(url, { url = it }, "URL del script (termina en /exec)", teclado = KeyboardType.Uri, marcador = "https://script.google.com/macros/s/…/exec")
                    CampoTexto(clave, { clave = it }, "Clave", mono = true, ayuda = "La que aparece en el registro al ejecutar «configurar».")
                    if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    BotonPrimario(if (probando) "Leyendo el correo…" else "Guardar y probar", ::guardarYProbar, habilitado = !probando && url.isNotBlank() && clave.isNotBlank())
                }
                prueba?.let { (total, conNumero, ejemplos) ->
                    Tarjeta {
                        TituloTarjeta("Resultado", "$total correos encontrados · $conNumero con número de expediente")
                        if (total == 0) {
                            Text(
                                "No hay avisos en los últimos 15 días con esa búsqueda. Revisa la línea CONSULTA del script.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            for (a in ejemplos) Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        },
    )
}

/** Ajustes → Drive: conexión con el script de Google del estudio. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PestanaDrive(alAbrirExpediente: (String) -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val copiar = rememberCopiar()
    val uri = LocalUriHandler.current
    val alcance = rememberCoroutineScope()
    val cfg = d.config
    var url by remember { mutableStateOf(cfg.driveUrl?.takeIf { it != "demo" } ?: "") }
    var clave by remember { mutableStateOf(cfg.driveToken?.takeIf { it != "demo" } ?: "") }
    var probando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var prueba by remember { mutableStateOf<Pair<CatalogoDrive, ResultadoEmparejamiento>?>(null) }

    fun copiarScript() {
        alcance.launch {
            try {
                copiar(leerScript("expedita-drive.gs"))
                avisar("Script copiado. Pégalo en script.google.com.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                avisar("No se pudo copiar")
            }
        }
    }

    fun guardarYProbar() {
        error = null
        prueba = null
        probando = true
        alcance.launch {
            try {
                val catalogo = estudio.c.drive.catalogo(url.trim(), clave.trim(), true)
                estudio.c.config.guardar(Cambios<ConfigOrg>().fijar("drive_url", url.trim()).fijar("drive_token", clave.trim()))
                prueba = catalogo to emparejar(d.expedientes, catalogo)
                avisar("Drive conectado. ${catalogo.carpetas.size} carpetas en «${catalogo.raiz}».")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo conectar."
            } finally {
                probando = false
            }
        }
    }

    val conectado = !cfg.driveUrl.isNullOrEmpty() && !cfg.driveToken.isNullOrEmpty() && cfg.driveUrl != "demo"

    PanelesAjustes(
        {
            Tarjeta {
                TituloTarjeta(
                    "Conectar el Drive del estudio",
                    "Expedita muestra en cada expediente los archivos de la carpeta del cliente. Solo lee nombres y enlaces: los archivos se quedan en el Drive con sus permisos de siempre.",
                )
                BotonContorno("Copiar script", ::copiarScript)
                ListaNumerada(
                    listOf(
                        "Con la cuenta dueña del Drive, entra a script.google.com y crea un proyecto nuevo.",
                        "Borra lo que aparece, pega el script (botón «Copiar script») y guarda.",
                        "En la línea `CARPETA_RAIZ` pega el ID de la carpeta de clientes: lo que va después de `/folders/` en la dirección de la carpeta.",
                        "Elige la función **configurar**, pulsa **Ejecutar** y autoriza. En el registro aparece la **CLAVE**.",
                        "**Implementar → Nueva implementación → Aplicación web**: «Ejecutar como: Yo» y «Quién tiene acceso: Cualquier usuario». Copia la URL que termina en `/exec`.",
                        "Pega la URL y la clave aquí y pulsa «Guardar y probar».",
                    ),
                )
                BotonTexto("Abrir script.google.com", { uri.openUri(URL_SCRIPTS) })
            }
        },
        {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Tarjeta {
                    TituloTarjeta(
                        if (conectado) "Conexión" else "Datos de conexión",
                        if (conectado) "El Drive está conectado. Puedes cambiar la dirección o la clave y volver a probar." else null,
                    )
                    CampoTexto(url, { url = it }, "URL del script (termina en /exec)", teclado = KeyboardType.Uri, marcador = "https://script.google.com/macros/s/…/exec")
                    CampoTexto(clave, { clave = it }, "Clave", mono = true, ayuda = "La que aparece en el registro al ejecutar «configurar».")
                    if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    BotonPrimario(if (probando) "Leyendo el Drive…" else "Guardar y probar", ::guardarYProbar, habilitado = !probando && url.isNotBlank() && clave.isNotBlank())
                }
                prueba?.let { (catalogo, r) ->
                    Tarjeta {
                        TituloTarjeta(
                            "Resultado",
                            "${catalogo.carpetas.size} carpetas en «${catalogo.raiz}» · ${r.porExpediente.size} de ${d.expedientes.size} expedientes con carpeta",
                        )
                        if (r.sinCarpeta.isNotEmpty()) {
                            Text("Expedientes sin carpeta (${r.sinCarpeta.size})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                "Asígnales su carpeta desde la sección Documentos de cada expediente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            for (e in r.sinCarpeta.take(30)) {
                                Text(
                                    "${etiquetaExp(e)} · ${e.cliente ?: e.demandante ?: "sin cliente"}",
                                    Modifier.clickable { alAbrirExpediente(e.id) }.padding(vertical = 2.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (r.carpetasSinExpediente.isNotEmpty()) {
                            Text("Carpetas sin expediente (${r.carpetasSinExpediente.size})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            for (cp in r.carpetasSinExpediente.take(30)) {
                                Text(cp.nombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
    )
}
