package pe.expedita.application

/**
 * Todos los adaptadores que necesita la aplicación. Se arma una sola vez al arrancar.
 * Es una `data class` para poder sustituir un puerto con `copy(...)` (por ejemplo, en pruebas).
 */
data class Contenedor(
    val auth: AuthPort,
    val expedientes: ExpedienteRepo,
    val acciones: AccionRepo,
    val notificaciones: NotificacionRepo,
    val audiencias: AudienciaRepo,
    val movimientosCej: MovimientosCejRepo,
    val visitas: VisitaRepo,
    val juzgados: JuzgadoRepo,
    val config: ConfigRepo,
    val equipo: EquipoRepo,
    val enlaces: EnlacesClienteRepo,
    val modelos: ModeloRepo,
    val word: GeneradorWord,
    val auditoria: AuditoriaRepo,
    val cambios: CanalCambios,
    val ia: AsistenteIA,
    val excel: LectorExcel,
    val drive: DrivePort,
    val gmail: GmailPort,
    val reloj: Reloj,
)
