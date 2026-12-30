package pe.expedita.infrastructure

import pe.expedita.application.Contenedor
import pe.expedita.application.Reloj
import pe.expedita.domain.shared.hoyEnLima
import pe.expedita.infrastructure.excel.LectorExcelXlsx
import pe.expedita.infrastructure.google.ClienteAppsScript
import pe.expedita.infrastructure.ia.AsistenteClaude
import pe.expedita.infrastructure.memoria.DriveDemo
import pe.expedita.infrastructure.memoria.GmailDemo
import pe.expedita.infrastructure.memoria.OpcionesMemoria
import pe.expedita.infrastructure.memoria.contenedorMemoria
import pe.expedita.infrastructure.memoria.sembrarDemo
import pe.expedita.infrastructure.supabase.*
import pe.expedita.infrastructure.word.GeneradorWordDocx

/** Si cambia la semilla de demostración, se descarta la copia guardada. */
private const val VERSION_SEMILLA = "4"
private const val PREFIJO_DEMO = "expedita-demo"

private val RELOJ_LIMA = object : Reloj {
    override fun hoy() = hoyEnLima()
}

/**
 * Raíz de composición: el único lugar que conoce los adaptadores concretos.
 *
 * Sin [config] (o sin dirección/clave de Supabase) devuelve el contenedor de demostración: datos
 * ficticios en memoria, guardados en [almacen] (localStorage en la web). Con ellos, devuelve el
 * contenedor respaldado por Supabase, con las escrituras propias reflejadas al instante.
 */
suspend fun crearContenedor(
    config: ConfigExpedita? = null,
    almacen: AlmacenLocal = almacenLocalPlataforma(),
): Contenedor {
    if (config == null || !config.supabaseConfigurado) return crearContenedorDemo(almacen)

    val sb = ClienteSupabase(config)
    val auth = AuthSupabase(sb)
    val org = auth.orgId
    val google = ClienteAppsScript()
    return conCambiosLocales(
        Contenedor(
            auth = auth,
            expedientes = ExpedientesSupabase(sb, org),
            acciones = AccionesSupabase(sb, org),
            notificaciones = notificacionesSupabase(sb, org),
            audiencias = audienciasSupabase(sb, org),
            movimientosCej = MovimientosCejSupabase(sb, org),
            visitas = VisitasSupabase(sb, org),
            juzgados = JuzgadosSupabase(sb, org),
            config = ConfigSupabase(sb, org),
            equipo = EquipoSupabase(sb, org),
            enlaces = EnlacesClienteSupabase(sb, org),
            modelos = modelosSupabase(sb, org),
            word = GeneradorWordDocx,
            auditoria = AuditoriaSupabase(sb, org),
            cambios = CambiosSupabase(sb, org),
            ia = AsistenteClaude(sb),
            excel = LectorExcelXlsx,
            drive = google.drive,
            gmail = google.gmail,
            reloj = RELOJ_LIMA,
        ),
    )
}

/** Contenedor de demostración (sin Supabase), con la semilla ficticia ya cargada. */
suspend fun crearContenedorDemo(almacen: AlmacenLocal = almacenLocalPlataforma()): Contenedor {
    try {
        if (almacen.leer("$PREFIJO_DEMO:version") != VERSION_SEMILLA) {
            almacen.claves().filter { it.startsWith("$PREFIJO_DEMO:") }.forEach { almacen.quitar(it) }
            almacen.escribir("$PREFIJO_DEMO:version", VERSION_SEMILLA)
        }
    } catch (_: Exception) {
        /* sin almacenamiento: la demo vive solo en memoria */
    }
    val base = contenedorMemoria(OpcionesMemoria(almacen = almacen, prefijo = PREFIJO_DEMO, reloj = RELOJ_LIMA))
    val c = base.copy(excel = LectorExcelXlsx, drive = DriveDemo, gmail = GmailDemo)
    sembrarDemo(c)
    return c
}
