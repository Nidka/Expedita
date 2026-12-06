package pe.expedita.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import pe.expedita.ui.agenda.PantallaAgenda
import pe.expedita.domain.Rol
import pe.expedita.ui.ajustes.PantallaAjustes
import pe.expedita.ui.asistente.PantallaAsistente
import pe.expedita.ui.ayuda.PantallaCentroAyuda
import pe.expedita.ui.ayuda.TEMAS
import pe.expedita.ui.cuenta.PantallaCuenta
import pe.expedita.ui.escritos.PantallaEscritos
import pe.expedita.ui.panel.PantallaPanel
import pe.expedita.ui.primerospasos.DialogoBienvenida
import pe.expedita.ui.primerospasos.PantallaPrimerosPasos
import pe.expedita.ui.privacidad.PantallaPrivacidad
import pe.expedita.ui.reportes.PantallaReportes
import pe.expedita.ui.tema.IconosEstudio
import pe.expedita.ui.componentes.Michi
import pe.expedita.ui.bandeja.LocalSinoe
import pe.expedita.ui.bandeja.PantallaBandeja
import pe.expedita.ui.bandeja.SinoeEstado
import pe.expedita.ui.buscador.Buscador
import pe.expedita.ui.buscador.DestinoBusqueda
import pe.expedita.ui.agenda.DialogoAudiencia
import pe.expedita.ui.calculadora.PantallaCalculadora
import pe.expedita.ui.ronda.PantallaRonda
import pe.expedita.ui.visitas.PantallaVisitas
import pe.expedita.ui.tema.IconosCasos
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.utf16CodePoint
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.input.key.type
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.expedientes.PantallaExpedientes
import pe.expedita.ui.expedientes.PantallaFicha
import pe.expedita.ui.hoy.PantallaHoy
import pe.expedita.ui.registrar.PantallaRegistrar
import pe.expedita.ui.tema.Iconos
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Destinos de primer nivel (navegacion.ts), en el mismo orden y grupos que la web. */
private class Destino(
    val texto: String,
    val corto: String,
    val icono: ImageVector,
    val ruta: Any,
    val pestana: Boolean,
    val grupo: String,
    val insignia: Boolean = false,
    val soloAdmin: Boolean = false,
    /** Atajo «G» y luego esta tecla (navegacion.ts). */
    val tecla: Char? = null,
)

private const val GRUPO_DIA = "Día a día"
private const val GRUPO_CASOS = "Casos"
private const val GRUPO_ESTUDIO = "Estudio"

private val DESTINOS = listOf(
    Destino("Hoy", "Hoy", Iconos.Hoy, RutaHoy, true, GRUPO_DIA, tecla = 'h'),
    Destino("Notificaciones", "Avisos", IconosCasos.Campana, RutaBandeja(), true, GRUPO_DIA, insignia = true, tecla = 'n'),
    Destino("Agenda", "Agenda", Iconos.Agenda, RutaAgenda(), true, GRUPO_DIA, tecla = 'a'),
    Destino("Visitas", "Visitas", IconosCasos.Mapa, RutaVisitas, false, GRUPO_DIA, tecla = 'v'),
    Destino("Ronda CEJ", "Ronda", IconosCasos.Ronda, RutaRonda, false, GRUPO_DIA, tecla = 'o'),
    Destino("Expedientes", "Expedientes", Iconos.Expedientes, RutaExpedientes(), true, GRUPO_CASOS, tecla = 'e'),
    Destino("Registrar acción", "Registrar", Iconos.Registrar, RutaRegistrar(), false, GRUPO_CASOS),
    Destino("Escritos", "Escritos", IconosEstudio.Escritos, RutaEscritos(), false, GRUPO_CASOS, tecla = 's'),
    Destino("Calculadora", "Plazos", IconosCasos.Calculadora, RutaCalculadora, false, GRUPO_CASOS, tecla = 'l'),
    Destino("Panel", "Panel", IconosEstudio.Panel, RutaPanel, false, GRUPO_ESTUDIO, tecla = 'p'),
    Destino("Reportes", "Reportes", IconosEstudio.Reportes, RutaReportes, false, GRUPO_ESTUDIO, tecla = 'r'),
    Destino("Asistente", "Asistente", IconosEstudio.Asistente, RutaAsistente, false, GRUPO_ESTUDIO, tecla = 'i'),
    Destino("Ajustes", "Ajustes", IconosEstudio.Ajustes, RutaAjustes(), false, GRUPO_ESTUDIO, soloAdmin = true, tecla = 'c'),
)

/** Va al pie del menú lateral, fuera de los grupos. */
private val DESTINO_AYUDA = Destino("Ayuda", "Ayuda", IconosEstudio.Ayuda, RutaAyuda(), false, GRUPO_ESTUDIO, tecla = 'y')
private val DESTINO_CUENTA = Destino("Mi cuenta", "Cuenta", IconosEstudio.Cuenta, RutaCuenta(), false, GRUPO_ESTUDIO)

private fun NavDestination?.esDe(ruta: Any): Boolean =
    this != null && when (ruta) {
        is RutaHoy -> hasRoute<RutaHoy>()
        is RutaAgenda -> hasRoute<RutaAgenda>()
        is RutaExpedientes -> hasRoute<RutaExpedientes>() || hasRoute<RutaFicha>()
        is RutaRegistrar -> hasRoute<RutaRegistrar>()
        is RutaBandeja -> hasRoute<RutaBandeja>()
        is RutaVisitas -> hasRoute<RutaVisitas>()
        is RutaRonda -> hasRoute<RutaRonda>()
        is RutaCalculadora -> hasRoute<RutaCalculadora>()
        is RutaEscritos -> hasRoute<RutaEscritos>()
        is RutaPanel -> hasRoute<RutaPanel>()
        is RutaReportes -> hasRoute<RutaReportes>()
        is RutaAsistente -> hasRoute<RutaAsistente>()
        is RutaAjustes -> hasRoute<RutaAjustes>()
        is RutaAyuda -> hasRoute<RutaAyuda>() || hasRoute<RutaPrimerosPasos>()
        is RutaCuenta -> hasRoute<RutaCuenta>()
        else -> false
    }

/** Marco de la app: barra inferior en pantallas estrechas, rail lateral en las anchas. */
@Composable
fun Shell(estudio: EstudioEnVivo) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val alcance = androidx.compose.runtime.rememberCoroutineScope()
    val avisar: (String) -> Unit = { texto -> alcance.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(texto) } }
    val sesionApp = LocalSesionApp.current
    var buscando by remember { mutableStateOf(false) }
    var audiencia by remember { mutableStateOf<Pair<Boolean, String?>>(false to null) }
    val sinoe = remember(estudio) { SinoeEstado(estudio, avisar) }
    val datosVivos by estudio.datos.collectAsState()
    val pendientes = datosVivos.notificaciones.count { it.estado == pe.expedita.domain.EstadoNotificacion.PENDIENTE }
    androidx.compose.runtime.LaunchedEffect(sinoe) { sinoe.vigilar() }
    val entrada by nav.currentBackStackEntryAsState()
    val actual = entrada?.destination
    val esAdmin = datosVivos.sesion.miembro.rol == Rol.ADMIN
    val destinos = remember(esAdmin) { DESTINOS.filter { !it.soloAdmin || esAdmin } }

    fun ir(ruta: Any) {
        // Las rutas con argumentos (nueva notificación, texto para un escrito, pestaña…) no restauran el estado guardado.
        val conArgumentos = ruta is RutaRegistrar || (ruta is RutaBandeja && ruta.nueva) || (ruta is RutaEscritos && ruta != RutaEscritos()) ||
            (ruta is RutaAjustes && ruta.pestana != null) || (ruta is RutaAyuda && ruta.tema != null) || (ruta is RutaCuenta && ruta.recuperando) || (ruta is RutaAgenda && ruta.suscribir) || (ruta is RutaExpedientes && ruta.nuevo)
        nav.navigate(ruta) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = !conArgumentos
        }
    }

    /** Las pantallas de la fase 2B navegan con direcciones de la web («/ajustes?pestana=sinoe»): se traducen a rutas tipadas. */
    fun navegarARuta(path: String) {
        when (val r = rutaDesdePath(path)) {
            null -> avisar("Esa página no existe.")
            is RutaFicha, is RutaPrivacidad -> nav.navigate(r)
            else -> ir(r)
        }
    }

    // Enlaces profundos de la web (recuperar contraseña, calendario…): se abren una vez que hay sesión.
    androidx.compose.runtime.LaunchedEffect(Unit) { pe.expedita.rutaDeArranquePendiente()?.let { r -> if (r is RutaFicha) nav.navigate(r) else ir(r) } }

    // Atajos globales (atajos.tsx): «G» y letra para ir, R/N/E/A para crear, / buscar, ? atajos, T tema.
    // Se atienden en la fase de burbuja (onKeyEvent): si un campo de texto consumió la tecla, no se interpreta como atajo.
    val foco = remember { androidx.compose.ui.focus.FocusRequester() }
    // Sin foco en el árbol de Compose no llegan teclas: se pide al abrir, al cerrar cuadros y con cada clic (antes que los hijos).
    androidx.compose.runtime.LaunchedEffect(buscando, audiencia.first) { runCatching { foco.requestFocus() } }
    var verAtajos by remember { mutableStateOf(false) }
    var esperandoG by remember { mutableStateOf<kotlin.time.TimeMark?>(null) }
    val alternarTema = LocalAlternarTema.current
    val irA = remember(destinos) { destinos.filter { it.tecla != null } + DESTINO_AYUDA }
    fun atajo(ev: androidx.compose.ui.input.key.KeyEvent): Boolean {
        if (ev.type != KeyEventType.KeyDown || ev.isCtrlPressed || ev.isMetaPressed || ev.isAltPressed) return false
        val c = ev.utf16CodePoint.takeIf { it in 32..0xFFFF }?.toChar()?.lowercaseChar() ?: return false
        val g = esperandoG
        if (g != null) {
            esperandoG = null
            if (g.elapsedNow() < 1200.milliseconds) {
                irA.firstOrNull { it.tecla == c }?.let { ir(it.ruta); return true }
            }
            return false
        }
        when (c) {
            'g' -> esperandoG = kotlin.time.TimeSource.Monotonic.markNow()
            '/' -> buscando = true
            '?' -> verAtajos = true
            't' -> alternarTema()
            'r' -> ir(RutaRegistrar())
            'n' -> ir(RutaBandeja(nueva = true))
            'e' -> ir(RutaExpedientes(nuevo = true))
            'a' -> audiencia = true to null
            else -> return false
        }
        return true
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().focusRequester(foco).focusable()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (e.type == PointerEventType.Press) runCatching { foco.requestFocus() }
                    }
                }
            }
            .onPreviewKeyEvent { ev ->
            if (ev.type == KeyEventType.KeyDown && (ev.isCtrlPressed || ev.isMetaPressed) && ev.key == Key.K) {
                buscando = !buscando
                true
            } else {
                false
            }
        }.onKeyEvent(::atajo),
    ) {
        val amplio = maxWidth >= 840.dp
        CompositionLocalProvider(
            LocalEstudio provides estudio,
            LocalSnackbar provides snackbar,
            LocalAvisar provides avisar,
            LocalAnchoAmplio provides amplio,
            LocalSinoe provides sinoe,
            LocalBuscar provides { buscando = true },
            LocalProgramarAudiencia provides { audiencia = true to it },
            LocalNavegar provides ::navegarARuta,
            LocalVerAtajos provides { verAtajos = true },
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (!amplio) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            for (d in destinos.filter { it.pestana }) {
                                NavigationBarItem(
                                    selected = actual.esDe(d.ruta),
                                    onClick = { ir(d.ruta) },
                                    icon = { IconoDestino(d, pendientes) },
                                    label = { Text(d.corto, maxLines = 1) },
                                )
                            }
                        }
                    }
                },
            ) { relleno ->
                Row(Modifier.fillMaxSize().padding(relleno)) {
                    if (amplio) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                            header = {
                                Column(
                                    Modifier.padding(vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Michi(Pose.SENTADO, Modifier.size(40.dp))
                                    Text("Expedita", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                            },
                        ) {
                            Column(
                                Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                NavigationRailItem(
                                    selected = false,
                                    onClick = { buscando = true },
                                    icon = { Icon(Iconos.Buscar, contentDescription = null) },
                                    label = { Text("Buscar", maxLines = 1) },
                                    alwaysShowLabel = true,
                                )
                                var grupo = ""
                                for (d in destinos) {
                                    if (d.grupo != grupo) {
                                        grupo = d.grupo
                                        Text(
                                            grupo,
                                            Modifier.padding(top = 8.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    NavigationRailItem(
                                        selected = actual.esDe(d.ruta),
                                        onClick = { ir(d.ruta) },
                                        icon = { IconoDestino(d, pendientes) },
                                        label = { Text(d.texto, maxLines = 1) },
                                        alwaysShowLabel = true,
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                for (d in listOf(DESTINO_AYUDA, DESTINO_CUENTA)) {
                                    NavigationRailItem(
                                        selected = actual.esDe(d.ruta),
                                        onClick = { ir(d.ruta) },
                                        icon = { IconoDestino(d, 0) },
                                        label = { Text(d.texto, maxLines = 1) },
                                        alwaysShowLabel = true,
                                    )
                                }
                                TextButton({ verAtajos = true }) { Text("Atajos") }
                                if (!sesionApp.demo) TextButton({ sesionApp.cerrarSesion() }) { Text("Salir") }
                            }
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        if (!amplio) BarraSuperior(destinos, onRegistrar = { ir(RutaRegistrar()) }, onBuscar = { buscando = true }, onIr = ::ir, onPrivacidad = { nav.navigate(RutaPrivacidad) }, alAtajos = { verAtajos = true }, demo = sesionApp.demo, salir = { sesionApp.cerrarSesion() })
                        NavHost(nav, startDestination = RutaHoy, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            composable<RutaBandeja> { e ->
                                val r = e.toRoute<RutaBandeja>()
                                PantallaBandeja(abrirNueva = r.nueva, alAbrir = { nav.navigate(RutaFicha(it)) }, alRegistrar = { nav.navigate(it) })
                            }
                            composable<RutaRonda> { PantallaRonda(alAbrir = { nav.navigate(RutaFicha(it)) }, alIr = ::ir, alRegistrar = { nav.navigate(it) }) }
                            composable<RutaVisitas> { PantallaVisitas(alAbrir = { nav.navigate(RutaFicha(it)) }) }
                            composable<RutaEscritos> { e ->
                                val r = e.toRoute<RutaEscritos>()
                                PantallaEscritos(expedienteIdInicial = r.expedienteId, textoInicial = r.texto, abrirMembrete = r.membrete)
                            }
                            composable<RutaPanel> { PantallaPanel(alAbrirExpediente = { nav.navigate(RutaFicha(it)) }, alIr = ::navegarARuta) }
                            composable<RutaReportes> { PantallaReportes() }
                            composable<RutaAsistente> {
                                PantallaAsistente(alLlevarAEscritos = { texto, exp -> ir(RutaEscritos(expedienteId = exp, texto = texto)) })
                            }
                            composable<RutaAjustes> { e ->
                                val r = e.toRoute<RutaAjustes>()
                                PantallaAjustes(alNavegar = ::navegarARuta, alAbrirExpediente = { nav.navigate(RutaFicha(it)) }, pestanaInicial = r.pestana)
                            }
                            composable<RutaCuenta> { e -> PantallaCuenta(recuperando = e.toRoute<RutaCuenta>().recuperando) }
                            composable<RutaAyuda> { e -> PantallaCentroAyuda(alNavegar = ::navegarARuta, temaInicial = e.toRoute<RutaAyuda>().tema) }
                            composable<RutaPrimerosPasos> { PantallaPrimerosPasos(alNavegar = ::navegarARuta) }
                            composable<RutaPrivacidad> { PantallaPrivacidad() }
                            composable<RutaCalculadora> { PantallaCalculadora(alRegistrarNotificacion = { ir(RutaBandeja(nueva = true)) }) }
                            composable<RutaHoy> { PantallaHoy(alAbrir = { nav.navigate(RutaFicha(it)) }, alIr = ::ir, alRegistrar = { nav.navigate(it) }) }
                            composable<RutaAgenda> { e -> PantallaAgenda(alAbrir = { nav.navigate(RutaFicha(it)) }, suscribirAlInicio = e.toRoute<RutaAgenda>().suscribir) }
                            composable<RutaExpedientes> { e -> PantallaExpedientes(alAbrir = { nav.navigate(RutaFicha(it)) }, abrirNuevo = e.toRoute<RutaExpedientes>().nuevo) }
                            composable<RutaFicha> { e ->
                                val r = e.toRoute<RutaFicha>()
                                PantallaFicha(
                                    id = r.id,
                                    alVolver = { nav.popBackStack() },
                                    alRegistrar = { nav.navigate(RutaRegistrar(expedienteId = it)) },
                                    alRegistrarNotificacion = { nav.navigate(RutaRegistrar(notificacionId = it)) },
                                )
                            }
                            composable<RutaRegistrar> { e ->
                                val r = e.toRoute<RutaRegistrar>()
                                PantallaRegistrar(
                                    ruta = r,
                                    alTerminar = { id -> nav.navigate(RutaFicha(id)) { popUpTo<RutaRegistrar> { inclusive = true } } },
                                    alCancelar = { nav.popBackStack() },
                                )
                            }
                        }
                    }
                }
            }
            if (buscando) {
                Buscador(
                    alCerrar = { buscando = false },
                    destinos = destinos.map { DestinoBusqueda(it.texto, it.ruta) } + DestinoBusqueda(DESTINO_AYUDA.texto, DESTINO_AYUDA.ruta) +
                        TEMAS.map { DestinoBusqueda(it.titulo, RutaAyuda(it.id), grupo = "Ayuda", sub = it.resumen) },
                    alIr = ::ir,
                    alAbrir = { nav.navigate(RutaFicha(it)) },
                )
            }
            DialogoBienvenida(alNavegar = ::navegarARuta)
            if (verAtajos) DialogoAtajos(irA.map { AtajoIr(it.tecla!!, it.texto) }, alCerrar = { verAtajos = false })
            if (audiencia.first) DialogoAudiencia(alCerrar = { audiencia = false to null }, expedienteId = audiencia.second)
        }
    }
}

@Composable
private fun IconoDestino(d: Destino, pendientes: Int) {
    if (d.insignia && pendientes > 0) {
        BadgedBox(badge = { Badge { Text(if (pendientes > 99) "99+" else pendientes.toString()) } }) { Icon(d.icono, contentDescription = null) }
    } else {
        Icon(d.icono, contentDescription = null)
    }
}

@Composable
private fun BarraSuperior(destinos: List<Destino>, onRegistrar: () -> Unit, onBuscar: () -> Unit, onIr: (Any) -> Unit, onPrivacidad: () -> Unit, alAtajos: () -> Unit, demo: Boolean, salir: () -> Unit) {
    var mas by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Michi(Pose.SENTADO, Modifier.size(32.dp))
        Text("Expedita", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f).padding(start = 4.dp))
        IconButton(onBuscar) { Icon(Iconos.Buscar, contentDescription = "Buscar") }
        TextButton(onRegistrar) {
            Icon(Iconos.Registrar, contentDescription = null, Modifier.size(18.dp))
            Text("  Registrar acción")
        }
        Box {
            IconButton({ mas = true }) { Icon(Iconos.Mas, contentDescription = "Más secciones") }
            DropdownMenu(mas, { mas = false }) {
                for (d in destinos.filter { !it.pestana && it.ruta !is RutaRegistrar } + listOf(DESTINO_AYUDA, DESTINO_CUENTA)) {
                    DropdownMenuItem(text = { Text(d.texto) }, onClick = { mas = false; onIr(d.ruta) })
                }
                DropdownMenuItem(text = { Text("Atajos de teclado") }, onClick = { mas = false; alAtajos() })
                DropdownMenuItem(text = { Text("Aviso de privacidad") }, onClick = { mas = false; onPrivacidad() })
                if (!demo) DropdownMenuItem(text = { Text("Salir") }, onClick = { mas = false; salir() })
            }
        }
    }
}
