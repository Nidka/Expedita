package pe.expedita.ui.plataforma

/** Origen público de la app (para armar enlaces como `/avance/<token>`). Web: `window.location.origin`. Android/iOS: vacío (TODO: configurar). */
expect fun origenApp(): String

/** Si la plataforma ya sabe elegir un archivo del dispositivo (web hoy). */
expect val seleccionarArchivoDisponible: Boolean

/**
 * Pide al usuario que elija un archivo y entrega su nombre y contenido.
 * No hace nada si la persona cancela. [extensiones] como en el atributo `accept` de HTML (p. ej. «.xlsx»).
 */
expect fun seleccionarArchivo(extensiones: String, alElegir: (nombre: String, bytes: ByteArray) -> Unit)

/** Dirección con la que se abrió la app («/avance/<token>», «/privacidad»…). Web: `location.pathname` o, si el hash empieza por `#/`, el hash. Android/iOS: vacía. */
expect fun rutaInicial(): String

/** Si el sistema pide reducir el movimiento (web: `prefers-reduced-motion`). Android/iOS: falso por ahora. */
expect fun prefiereReducirMovimiento(): Boolean
