package pe.expedita.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.Contenedor
import pe.expedita.application.Sesion
import pe.expedita.domain.Accion
import pe.expedita.domain.Audiencia
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.Expediente
import pe.expedita.domain.Id
import pe.expedita.domain.Juzgado
import pe.expedita.domain.Notificacion
import pe.expedita.domain.Visita
import pe.expedita.domain.agenda.Contexto
import pe.expedita.domain.agenda.IndiceUltimaAccion
import pe.expedita.domain.agenda.Snapshot
import pe.expedita.domain.agenda.indiceUltimaAccion
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.Feriado

/** Tablas del estudio tal como las entrega el contenedor. */
data class Tablas(
    val expedientes: List<Expediente> = emptyList(),
    val acciones: List<Accion> = emptyList(),
    val notificaciones: List<Notificacion> = emptyList(),
    val audiencias: List<Audiencia> = emptyList(),
    val visitas: List<Visita> = emptyList(),
    val juzgados: List<Juzgado> = emptyList(),
    val config: ConfigOrg = ConfigOrg(orgId = "", diasSinMovimiento = 30),
    val feriados: List<Feriado> = emptyList(),
)

/**
 * Datos del estudio en vivo (el `Datos` de contexto.tsx): las tablas más lo derivado
 * (calendario hábil, índice por id, última acción por expediente), calculado una vez por carga.
 */
class Datos(
    val tablas: Tablas,
    val cargando: Boolean,
    val sesion: Sesion,
    val hoy: LocalDate,
) {
    val expedientes get() = tablas.expedientes
    val acciones get() = tablas.acciones
    val notificaciones get() = tablas.notificaciones
    val audiencias get() = tablas.audiencias
    val visitas get() = tablas.visitas
    val config get() = tablas.config
    val calendario: CalendarioHabil by lazy { CalendarioHabil(tablas.feriados, tablas.config.diasInhabiles) }
    val expPorId: Map<Id, Expediente> by lazy { tablas.expedientes.associateBy { it.id } }
    val ultimaAccion: IndiceUltimaAccion by lazy { indiceUltimaAccion(tablas.acciones) }
    val contexto: Contexto get() = Contexto(hoy, calendario, tablas.config.diasSinMovimiento)
    val snapshot: Snapshot get() = Snapshot(expedientes, acciones, notificaciones, audiencias, visitas)
}

private val TABLAS_VIGILADAS = listOf(
    "expedientes", "acciones", "notificaciones", "audiencias", "visitas", "visita_items", "juzgados", "config", "config_org",
)

/**
 * Cargador de los datos de un estudio (el `ProveedorDatos` de contexto.tsx).
 * Se suscribe a [pe.expedita.application.CanalCambios]: los cambios propios llegan al instante y los de otros usuarios
 * por Realtime; se agrupan en una ráfaga de 120 ms para no recargar varias veces.
 */
class EstudioEnVivo(val c: Contenedor, val sesion: Sesion, private val scope: CoroutineScope) {
    private val _datos = MutableStateFlow(Datos(Tablas(), cargando = true, sesion = sesion, hoy = c.reloj.hoy()))
    val datos: StateFlow<Datos> = _datos

    private val pendientes = LinkedHashSet<String>()
    private var temporizador: Job? = null
    private var ultimoError: String? = null
    val error: String? get() = ultimoError

    init {
        scope.launch {
            try {
                recargar(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ultimoError = e.message
            }
            _datos.update { Datos(it.tablas, cargando = false, sesion = sesion, hoy = c.reloj.hoy()) }
        }
        scope.launch {
            c.cambios.suscribir(TABLAS_VIGILADAS).collect { tabla ->
                pendientes.add(if (tabla == "config_org") "config" else if (tabla == "visita_items") "visitas" else tabla)
                temporizador?.cancel()
                temporizador = scope.launch {
                    delay(120)
                    val lote = pendientes.toList()
                    pendientes.clear()
                    for (t in lote) runCatching { recargar(t) }
                }
            }
        }
    }

    /** Recarga una tabla (o todas si [tabla] es null). */
    suspend fun recargar(tabla: String?) {
        var t = _datos.value.tablas
        val claves = if (tabla != null) listOf(tabla) else listOf("expedientes", "acciones", "notificaciones", "audiencias", "visitas", "juzgados", "config")
        for (k in claves) {
            t = when (k) {
                "expedientes" -> t.copy(expedientes = c.expedientes.listar())
                "acciones" -> t.copy(acciones = c.acciones.listar())
                "notificaciones" -> t.copy(notificaciones = c.notificaciones.listar())
                "audiencias" -> t.copy(audiencias = c.audiencias.listar())
                "visitas" -> t.copy(visitas = c.visitas.listarConItems())
                "juzgados" -> t.copy(juzgados = c.juzgados.listar())
                "config" -> t.copy(config = c.config.obtener(), feriados = c.config.feriados())
                else -> t
            }
            // Se publica tabla por tabla: la pantalla se va llenando sin esperar a la última.
            val tablasNuevas = t
            _datos.update { Datos(tablasNuevas, it.cargando, sesion, c.reloj.hoy()) }
        }
    }
}

/** Estado de la sesión (el `AppPrivada` de App.tsx). */
sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object Anonimo : EstadoSesion
    data class SinEstudio(val email: String) : EstadoSesion
    data class Dentro(val estudio: EstudioEnVivo) : EstadoSesion
}

class SesionApp(val c: Contenedor, private val scope: CoroutineScope, val demo: Boolean) {
    private val _estado = MutableStateFlow<EstadoSesion>(EstadoSesion.Cargando)
    val estado: StateFlow<EstadoSesion> = _estado

    /** Alcance propio del estudio: se cancela al cerrar la sesión para soltar las suscripciones. */
    private var alcanceEstudio: Job? = null

    init {
        comprobar()
        scope.launch { c.auth.alCambiar().collect { comprobar() } }
    }

    fun comprobar() {
        scope.launch {
            try {
                val sesion = c.auth.sesionActual()
                if (sesion != null) {
                    val actual = _estado.value
                    if (actual is EstadoSesion.Dentro && actual.estudio.sesion.miembro.id == sesion.miembro.id) return@launch
                    alcanceEstudio?.cancel()
                    val job = Job(scope.coroutineContext[Job])
                    alcanceEstudio = job
                    _estado.value = EstadoSesion.Dentro(EstudioEnVivo(c, sesion, CoroutineScope(scope.coroutineContext + job)))
                    return@launch
                }
                alcanceEstudio?.cancel()
                val sinEstudio = c.auth.usuarioSinEstudio()
                _estado.value = if (sinEstudio != null) EstadoSesion.SinEstudio(sinEstudio.email) else EstadoSesion.Anonimo
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _estado.value = EstadoSesion.Anonimo
            }
        }
    }

    fun cerrarSesion() {
        scope.launch {
            runCatching { c.auth.cerrarSesion() }
            alcanceEstudio?.cancel()
            _estado.value = EstadoSesion.Anonimo
            comprobar()
        }
    }
}

val LocalEstudio = staticCompositionLocalOf<EstudioEnVivo> { error("Falta EstudioEnVivo") }
val LocalSesionApp = staticCompositionLocalOf<SesionApp> { error("Falta SesionApp") }
val LocalAvisar = staticCompositionLocalOf<(String) -> Unit> { {} }
val LocalSnackbar = staticCompositionLocalOf<SnackbarHostState> { error("Falta SnackbarHostState") }

/** Clases de ancho de ventana (design-system.md, «Responsivo»). */
enum class ClaseAncho {
    /** Menos de 600 dp: celular. */
    COMPACTO,

    /** 600 a 839 dp: tableta vertical o ventana angosta. */
    MEDIO,

    /** 840 a 1279 dp: laptop. */
    AMPLIO,

    /** 1280 dp o más. */
    MUY_AMPLIO,
    ;

    companion object {
        fun de(anchoDp: Float): ClaseAncho = when {
            anchoDp < 600f -> COMPACTO
            anchoDp < 840f -> MEDIO
            anchoDp < 1280f -> AMPLIO
            else -> MUY_AMPLIO
        }
    }
}

val LocalClaseAncho = compositionLocalOf { ClaseAncho.COMPACTO }

/** True desde la clase AMPLIO (barra lateral, dos columnas). Equivale a `LocalClaseAncho >= AMPLIO`. */
val LocalAnchoAmplio = compositionLocalOf { false }

/** Margen lateral del contenido: 16 / 24 / 40 / 56 dp según la clase. */
@androidx.compose.runtime.Composable
fun margenLateral(): androidx.compose.ui.unit.Dp = when (LocalClaseAncho.current) {
    ClaseAncho.COMPACTO -> 16.dp
    ClaseAncho.MEDIO -> 24.dp
    ClaseAncho.AMPLIO -> 40.dp
    ClaseAncho.MUY_AMPLIO -> 56.dp
}

/** Ancho máximo del contenido: 1080 dp, o 1200 dp en muy amplio. */
@androidx.compose.runtime.Composable
fun anchoMaximo(): androidx.compose.ui.unit.Dp = if (LocalClaseAncho.current == ClaseAncho.MUY_AMPLIO) 1200.dp else 1080.dp

/** Columnas para grillas de tarjetas: 1 compacto, 2 medio, 3 desde amplio. */
@androidx.compose.runtime.Composable
fun columnasGrilla(): Int = when (LocalClaseAncho.current) {
    ClaseAncho.COMPACTO -> 1
    ClaseAncho.MEDIO -> 2
    else -> 3
}

/** True en celular (menos de 600 dp). */
@androidx.compose.runtime.Composable
fun esCompacto(): Boolean = LocalClaseAncho.current == ClaseAncho.COMPACTO
