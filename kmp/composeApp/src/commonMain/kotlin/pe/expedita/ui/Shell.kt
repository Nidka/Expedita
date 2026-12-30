package pe.expedita.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.LogotipoExpedita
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
import androidx.compose.material3.Snackbar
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
import pe.expedita.ui.tema.ModoEntrada
import pe.expedita.ui.tema.anilloFoco
import pe.expedita.ui.tema.rememberPrefBooleana
import pe.expedita.ui.tema.entradaPliegue
import pe.expedita.ui.tema.salidaPliegue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

/** Los cuatro destinos principales van siempre visibles; el resto, en dos grupos plegables. */
private const val GRUPO_PRINCIPAL = ""
private const val GRUPO_HERRAMIENTAS = "Herramientas"
private const val GRUPO_ESTUDIO = "Estudio"
private val GRUPOS_PLEGABLES = listOf(GRUPO_HERRAMIENTAS, GRUPO_ESTUDIO)

private val DESTINOS = listOf(
    Destino("Hoy", "Hoy", Iconos.Hoy, RutaHoy, true, GRUPO_PRINCIPAL, tecla = 'h'),
    Destino("Notificaciones", "Avisos", IconosCasos.Campana, RutaBandeja(), true, GRUPO_PRINCIPAL, insignia = true, tecla = 'n'),
    Destino("Agenda", "Agenda", Iconos.Agenda, RutaAgenda(), true, GRUPO_PRINCIPAL, tecla = 'a'),
    Destino("Expedientes", "Expedientes", Iconos.Expedientes, RutaExpedientes(), true, GRUPO_PRINCIPAL, tecla = 'e'),
    Destino("Registrar acción", "Registrar", Iconos.Registrar, RutaRegistrar(), false, GRUPO_HERRAMIENTAS),
    Destino("Escritos", "Escritos", IconosEstudio.Escritos, RutaEscritos(), false, GRUPO_HERRAMIENTAS, tecla = 's'),
    Destino("Calculadora", "Plazos", IconosCasos.Calculadora, RutaCalculadora, false, GRUPO_HERRAMIENTAS, tecla = 'l'),
    Destino("Visitas", "Visitas", IconosCasos.Mapa, RutaVisitas, false, GRUPO_HERRAMIENTAS, tecla = 'v'),
    Destino("Ronda CEJ", "Ronda", IconosCasos.Ronda, RutaRonda, false, GRUPO_HERRAMIENTAS, tecla = 'o'),
    Destino("Asistente", "Asistente", IconosEstudio.Asistente, RutaAsistente, false, GRUPO_HERRAMIENTAS, tecla = 'i'),
    Destino("Panel", "Panel", IconosEstudio.Panel, RutaPanel, false, GRUPO_ESTUDIO, tecla = 'p'),
    Destino("Reportes", "Reportes", IconosEstudio.Reportes, RutaReportes, false, GRUPO_ESTUDIO, tecla = 'r'),
    Destino("Equipo", "Equipo", IconosEstudio.Cuenta, RutaAjustes("equipo"), false, GRUPO_ESTUDIO, soloAdmin = true),
    Destino("Ajustes", "Ajustes", IconosEstudio.Ajustes, RutaAjustes(), false, GRUPO_ESTUDIO, tecla = 'c'),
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

/** Dónde está la persona: la pantalla y, en Ajustes, la sección (para distinguir «Equipo» de «Ajustes»). */
private class Ubicacion(val destino: NavDestination?, val pestana: String?) {
    fun esDe(ruta: Any): Boolean =
        if (ruta is RutaAjustes) destino != null && destino.hasRoute<RutaAjustes>() && ((ruta.pestana == "equipo") == (pestana == "equipo"))
        else destino.esDe(ruta)
}

/** Marco de la app: barra inferior en pantallas estrechas, rail lateral en las anchas. */
@Composable
fun Shell(estudio: EstudioEnVivo) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val transiciones = pe.expedita.ui.tema.transicionesPagina()
    val alcance = androidx.compose.runtime.rememberCoroutineScope()
    val avisar: (String) -> Unit = { texto -> alcance.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(texto) } }
    val sesionApp = LocalSesionApp.current
    var buscando by remember { mutableStateOf(false) }
    var audiencia by remember { mutableStateOf<Pair<Boolean, String?>>(false to null) }
    val sinoe = remember(estudio) { SinoeEstado(estudio) { texto -> avisar(texto) } }
    val datosVivos by estudio.datos.collectAsState()
    val pendientes = datosVivos.notificaciones.count { it.estado == pe.expedita.domain.EstadoNotificacion.PENDIENTE }
    androidx.compose.runtime.LaunchedEffect(sinoe) { sinoe.vigilar() }
    androidx.lifecycle.compose.LifecycleResumeEffect(estudio) {
        estudio.alVolver()
        onPauseOrDispose { }
    }
    val entrada by nav.currentBackStackEntryAsState()
    val pestanaAjustes = entrada?.takeIf { it.destination.hasRoute<RutaAjustes>() }?.let { e -> runCatching { e.toRoute<RutaAjustes>().pestana }.getOrNull() }
    val actual = Ubicacion(entrada?.destination, pestanaAjustes)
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
                        if (e.type == PointerEventType.Press) { ModoEntrada.porTeclado = false; runCatching { foco.requestFocus() } }
                    }
                }
            }
            .onPreviewKeyEvent { ev ->
            if (ev.type == KeyEventType.KeyDown) ModoEntrada.porTeclado = true
            if (ev.type == KeyEventType.KeyDown && (ev.isCtrlPressed || ev.isMetaPressed) && ev.key == Key.Comma) {
                ir(RutaAjustes("accesibilidad"))
                true
            } else if (ev.type == KeyEventType.KeyDown && (ev.isCtrlPressed || ev.isMetaPressed) && ev.key == Key.K) {
                buscando = !buscando
                true
            } else {
                false
            }
        }.onKeyEvent(::atajo),
    ) {
        val clase = ClaseAncho.de(maxWidth.value)
        val amplio = clase >= ClaseAncho.AMPLIO
        val medio = clase == ClaseAncho.MEDIO
        CompositionLocalProvider(
            LocalEstudio provides estudio,
            LocalSnackbar provides snackbar,
            LocalAvisar provides avisar,
            LocalClaseAncho provides clase,
            LocalAnchoAmplio provides amplio,
            LocalSinoe provides sinoe,
            LocalBuscar provides { buscando = true },
            LocalProgramarAudiencia provides { audiencia = true to it },
            LocalNavegar provides ::navegarARuta,
            LocalVerAtajos provides { verAtajos = true },
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { pe.expedita.ui.componentes.AnfitrionAvisos(snackbar) },
                bottomBar = { if (clase == ClaseAncho.COMPACTO) BarraInferior(destinos.filter { it.pestana }, actual, pendientes, ::ir) },
            ) { relleno ->
                Row(Modifier.fillMaxSize().padding(relleno)) {
                    if (medio) {
                        RielLateral(
                            destinos = destinos,
                            actual = actual,
                            pendientes = pendientes,
                            alIr = ::ir,
                            alBuscar = { buscando = true },
                        )
                    }
                    if (amplio) {
                        BarraLateral(
                            destinos = destinos,
                            actual = actual,
                            pendientes = pendientes,
                            nombre = datosVivos.sesion.miembro.nombre,
                            demo = sesionApp.demo,
                            alIr = ::ir,
                            alBuscar = { buscando = true },
                            alAtajos = { verAtajos = true },
                            alAccesibilidad = { ir(RutaAjustes("accesibilidad")) },
                            alSalir = { sesionApp.cerrarSesion() },
                        )
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        if (!amplio && !medio) BarraSuperior(destinos, onBuscar = { buscando = true }, onIr = ::ir, onPrivacidad = { nav.navigate(RutaPrivacidad) }, alAtajos = { verAtajos = true }, alAccesibilidad = { ir(RutaAjustes("accesibilidad")) }, demo = sesionApp.demo, salir = { sesionApp.cerrarSesion() })
                        // Barra fina mientras se cargan los datos del estudio (no hay otro estado de sincronización/guardado en Datos).
                        pe.expedita.ui.componentes.BarraProgresoFina(datosVivos.cargando)
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        NavHost(
                            nav,
                            startDestination = RutaHoy,
                            modifier = Modifier.widthIn(max = anchoMaximo()).fillMaxSize(),
                            // Sin animación de tamaño entre pantallas: solo el relevo de fundidos.
                            sizeTransform = null,
                            enterTransition = { transiciones.entrada },
                            exitTransition = { transiciones.salida },
                            popEnterTransition = { transiciones.entrada },
                            popExitTransition = { transiciones.salida },
                        ) {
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
            }
            if (buscando) {
                Buscador(
                    alCerrar = { buscando = false },
                    destinos = destinos.map { DestinoBusqueda(it.texto, it.ruta, atajo = it.tecla?.let { t -> "G ${t.uppercaseChar()}" }) } + DestinoBusqueda(DESTINO_AYUDA.texto, DESTINO_AYUDA.ruta, atajo = "G Y") +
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
private fun TituloGrupoMenu(texto: String) {
    Text(
        texto.uppercase(),
        Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
        color = ExpeditaTema.colores.grafito,
    )
}

/** Entradas de menú de los grupos «Herramientas» y «Estudio» (menú «Más» del celular y de la tableta). */
@Composable
private fun EntradasGrupos(destinos: List<Destino>, alElegir: (Destino) -> Unit) {
    for (g in GRUPOS_PLEGABLES) {
        val items = destinos.filter { it.grupo == g }
        if (items.isEmpty()) continue
        TituloGrupoMenu(g)
        for (d in items) {
            DropdownMenuItem(
                text = { Text(d.texto) },
                leadingIcon = { Icon(d.icono, contentDescription = null, modifier = Modifier.size(20.dp)) },
                onClick = { alElegir(d) },
            )
        }
    }
}

@Composable
private fun BarraSuperior(
    destinos: List<Destino>,
    onBuscar: () -> Unit,
    onIr: (Any) -> Unit,
    onPrivacidad: () -> Unit,
    alAtajos: () -> Unit,
    alAccesibilidad: () -> Unit,
    demo: Boolean,
    salir: () -> Unit,
) {
    var mas by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pe.expedita.ui.tema.LogotipoExpedita(Modifier.weight(1f), tamaño = 24.dp)
        pe.expedita.ui.componentes.ConTooltip("Buscar", "Ctrl K") { IconButton(onBuscar, Modifier.size(48.dp).anilloFoco(CircleShape)) { Icon(Iconos.Buscar, contentDescription = "Buscar") } }
        Box {
            IconButton({ mas = true }, Modifier.size(48.dp).anilloFoco(CircleShape)) { Icon(Iconos.Mas, contentDescription = "Más secciones") }
            DropdownMenu(mas, { mas = false }) {
                EntradasGrupos(destinos) { mas = false; onIr(it.ruta) }
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = ExpeditaTema.colores.linea)
                DropdownMenuItem(text = { Text(DESTINO_AYUDA.texto) }, onClick = { mas = false; onIr(DESTINO_AYUDA.ruta) })
                DropdownMenuItem(text = { Text(DESTINO_CUENTA.texto) }, onClick = { mas = false; onIr(DESTINO_CUENTA.ruta) })
                DropdownMenuItem(text = { Text("Accesibilidad") }, onClick = { mas = false; alAccesibilidad() })
                DropdownMenuItem(text = { Text("Atajos de teclado") }, onClick = { mas = false; alAtajos() })
                DropdownMenuItem(text = { Text("Aviso de privacidad") }, onClick = { mas = false; onPrivacidad() })
                if (!demo) DropdownMenuItem(text = { Text("Salir") }, onClick = { mas = false; salir() })
            }
        }
    }
}

/**
 * Barra lateral de escritorio (≥ 840 dp): fondo Tinta, logo arriba y ítems de 40 dp. Los cuatro destinos principales
 * van siempre visibles; «Herramientas» y «Estudio» se pliegan con animación y recuerdan su estado. Ayuda y la cuenta, abajo.
 */
@Composable
private fun BarraLateral(
    destinos: List<Destino>,
    actual: Ubicacion,
    pendientes: Int,
    nombre: String,
    demo: Boolean,
    alIr: (Any) -> Unit,
    alBuscar: () -> Unit,
    alAtajos: () -> Unit,
    alAccesibilidad: () -> Unit,
    alSalir: () -> Unit,
) {
    val x = ExpeditaTema.colores
    Column(Modifier.width(248.dp).fillMaxHeight().background(x.lateralFondo).padding(horizontal = 12.dp, vertical = 16.dp)) {
        LogotipoExpedita(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 20.dp), color = x.lateralActivoTexto, tamaño = 26.dp)
        val scroll = rememberScrollState()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ItemLateral("Buscar", Iconos.Buscar, false, alBuscar, nota = "Ctrl K")
                for (d in destinos.filter { it.grupo == GRUPO_PRINCIPAL }) {
                    ItemLateral(d.texto, d.icono, actual.esDe(d.ruta), { alIr(d.ruta) }, cuenta = if (d.insignia) pendientes else 0)
                }
                for (g in GRUPOS_PLEGABLES) {
                    val items = destinos.filter { it.grupo == g }
                    if (items.isEmpty()) continue
                    GrupoPlegable(g, items, actual, alIr)
                }
            }
            if (scroll.canScrollBackward) {
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(24.dp).background(Brush.verticalGradient(listOf(x.lateralFondo, Color.Transparent))))
            }
            if (scroll.canScrollForward) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(24.dp).background(Brush.verticalGradient(listOf(Color.Transparent, x.lateralFondo))))
            }
        }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ItemLateral(DESTINO_AYUDA.texto, DESTINO_AYUDA.icono, actual.esDe(DESTINO_AYUDA.ruta), { alIr(DESTINO_AYUDA.ruta) })
            Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().height(1.dp).background(x.lateralActivoFondo))
            var menuCuenta by remember { mutableStateOf(false) }
            Box {
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                        .anilloFoco(MaterialTheme.shapes.small, x.lateralActivoTexto)
                        .clickable(role = Role.Button, onClickLabel = "Menú de la cuenta") { menuCuenta = true }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(x.sello), contentAlignment = Alignment.Center) {
                        Text(
                            nombre.trim().firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(nombre.ifBlank { "Mi cuenta" }, style = MaterialTheme.typography.labelLarge, color = x.lateralActivoTexto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Mi cuenta", style = MaterialTheme.typography.bodySmall, color = x.lateralGrupo, maxLines = 1)
                    }
                    Icon(Iconos.Mas, contentDescription = null, tint = x.lateralTexto, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(menuCuenta, { menuCuenta = false }) {
                    DropdownMenuItem(text = { Text("Mi cuenta") }, onClick = { menuCuenta = false; alIr(DESTINO_CUENTA.ruta) })
                    DropdownMenuItem(text = { Text("Accesibilidad") }, trailingIcon = { Text("Ctrl ,", style = ExpeditaTema.mono.copy(fontSize = 12.sp), color = x.grafito) }, onClick = { menuCuenta = false; alAccesibilidad() })
                    DropdownMenuItem(text = { Text("Atajos de teclado") }, trailingIcon = { Text("?", style = ExpeditaTema.mono.copy(fontSize = 12.sp), color = x.grafito) }, onClick = { menuCuenta = false; alAtajos() })
                    if (!demo) DropdownMenuItem(text = { Text("Salir", color = x.lacre) }, onClick = { menuCuenta = false; alSalir() })
                }
            }
        }
    }
}

/** Grupo de la barra lateral con encabezado que pliega/despliega (200 ms); recuerda su estado y se abre si contiene la pantalla actual. */
@Composable
private fun GrupoPlegable(grupo: String, items: List<Destino>, actual: Ubicacion, alIr: (Any) -> Unit) {
    val x = ExpeditaTema.colores
    val abiertoGuardado = rememberPrefBooleana("expedita.nav.$grupo", false)
    val contieneActual = items.any { actual.esDe(it.ruta) }
    val abierto = abiertoGuardado.value || contieneActual
    val giro by androidx.compose.animation.core.animateFloatAsState(if (abierto) 180f else 0f, pe.expedita.ui.tema.tweenCorto(), label = "giro")
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 36.dp).clip(MaterialTheme.shapes.small)
            .anilloFoco(MaterialTheme.shapes.small, x.lateralActivoTexto)
            .clickable(role = Role.Button, onClickLabel = if (abierto) "Plegar $grupo" else "Desplegar $grupo") { abiertoGuardado.value = !abierto }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            grupo.uppercase(),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = x.lateralGrupo,
        )
        Icon(Iconos.Abajo, contentDescription = null, tint = x.lateralGrupo, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = giro })
    }
    AnimatedVisibility(abierto, enter = entradaPliegue(), exit = salidaPliegue()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (d in items) ItemLateral(d.texto, d.icono, actual.esDe(d.ruta), { alIr(d.ruta) })
        }
    }
}

@Composable
private fun ItemLateral(
    texto: String,
    iconoVector: ImageVector,
    activo: Boolean,
    alPulsar: () -> Unit,
    cuenta: Int = 0,
    nota: String? = null,
    icono: Boolean = true,
) {
    val x = ExpeditaTema.colores
    val color = if (activo) x.lateralActivoTexto else x.lateralTexto
    val alto = if (pe.expedita.ui.tema.LocalPreferenciasAccesibilidad.current.objetivosGrandes) 48.dp else 40.dp
    Row(
        Modifier.fillMaxWidth().height(alto).clip(MaterialTheme.shapes.small)
            .background(if (activo) x.lateralActivoFondo else Color.Transparent)
            .anilloFoco(MaterialTheme.shapes.small, x.lateralActivoTexto)
            .clickable(role = Role.Tab, onClick = alPulsar)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icono) Icon(iconoVector, contentDescription = null, tint = color, modifier = Modifier.size(20.dp)) else Spacer(Modifier.size(20.dp))
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (cuenta > 0) {
            pe.expedita.ui.tema.NumeroAnimado(cuenta) { n -> Text(if (n > 99) "99+" else n.toString(), style = ExpeditaTema.mono.copy(fontSize = 13.sp), color = color) }
        } else if (nota != null) {
            Text(nota, style = ExpeditaTema.mono.copy(fontSize = 12.sp), color = x.lateralGrupo)
        }
    }
}

/** Barra inferior de celular: fondo Hoja, borde superior Línea, los 4 destinos principales con ícono de 22 dp y etiqueta; insignia en Lacre. */
@Composable
private fun BarraInferior(destinos: List<Destino>, actual: Ubicacion, pendientes: Int, alIr: (Any) -> Unit) {
    val x = ExpeditaTema.colores
    Column(Modifier.background(x.hoja).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(x.linea))
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            for (d in destinos) {
                val activo = actual.esDe(d.ruta)
                val color = if (activo) x.tinta else x.grafito
                Column(
                    Modifier.weight(1f).fillMaxHeight().anilloFoco(MaterialTheme.shapes.small).clickable(role = Role.Tab, onClick = { alIr(d.ruta) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BadgedBox(
                        badge = {
                            if (d.insignia && pendientes > 0) {
                                Badge(containerColor = x.lacre, contentColor = Color.White) { pe.expedita.ui.tema.NumeroAnimado(pendientes) { n -> Text(if (n > 99) "99+" else n.toString()) } }
                            }
                        },
                    ) { Icon(d.icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp)) }
                    Text(
                        d.corto,
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Medium),
                        color = color,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Riel lateral de tableta (600–839 dp): 80 dp, fondo Tinta, los 4 principales y «Más» con los mismos grupos que la barra lateral. */
@Composable
private fun RielLateral(
    destinos: List<Destino>,
    actual: Ubicacion,
    pendientes: Int,
    alIr: (Any) -> Unit,
    alBuscar: () -> Unit,
) {
    val x = ExpeditaTema.colores
    Column(
        Modifier.width(80.dp).fillMaxHeight().background(x.lateralFondo).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        pe.expedita.ui.tema.SimboloExpedita(Modifier.padding(bottom = 16.dp).size(width = 32.dp, height = 28.dp), color = x.lateralActivoTexto)
        val principales = destinos.filter { it.pestana }
        val otros = destinos.filterNot { it.pestana }
        var mas by remember { mutableStateOf(false) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ItemRiel("Buscar", Iconos.Buscar, false, alBuscar, 0)
            for (d in principales) {
                ItemRiel(d.corto, d.icono, actual.esDe(d.ruta), { alIr(d.ruta) }, if (d.insignia) pendientes else 0)
            }
            if (otros.isNotEmpty()) {
                Box {
                    ItemRiel("Más", Iconos.Mas, otros.any { actual.esDe(it.ruta) }, { mas = true }, 0)
                    DropdownMenu(mas, { mas = false }) {
                        EntradasGrupos(otros) { mas = false; alIr(it.ruta) }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = x.linea)
                        DropdownMenuItem(text = { Text(DESTINO_AYUDA.texto) }, onClick = { mas = false; alIr(DESTINO_AYUDA.ruta) })
                        DropdownMenuItem(text = { Text(DESTINO_CUENTA.texto) }, onClick = { mas = false; alIr(DESTINO_CUENTA.ruta) })
                        DropdownMenuItem(text = { Text("Accesibilidad") }, onClick = { mas = false; alIr(RutaAjustes("accesibilidad")) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemRiel(texto: String, icono: ImageVector, activo: Boolean, alPulsar: () -> Unit, cuenta: Int) {
    val x = ExpeditaTema.colores
    val color = if (activo) x.lateralActivoTexto else x.lateralTexto
    Column(
        Modifier.width(64.dp).heightIn(min = 56.dp).clip(MaterialTheme.shapes.small)
            .background(if (activo) x.lateralActivoFondo else Color.Transparent)
            .anilloFoco(MaterialTheme.shapes.small, x.lateralActivoTexto)
            .clickable(role = Role.Tab, onClick = alPulsar)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BadgedBox(
            badge = {
                if (cuenta > 0) Badge(containerColor = x.lacre, contentColor = Color.White) { pe.expedita.ui.tema.NumeroAnimado(cuenta) { n -> Text(if (n > 99) "99+" else n.toString()) } }
            },
        ) { Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp)) }
        Text(
            texto,
            Modifier.padding(top = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Medium),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
