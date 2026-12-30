package pe.expedita.ui.ayuda

// Generado a partir de src/ui/ayuda/pasos.ts de la app web.

/** Texto de cada paso de la guía de primeros pasos. `accion.a` es una ruta de la web («/ajustes?pestana=importar») o «#recorrido». */
class TextoPaso(
    val titulo: String,
    val porQue: String,
    val como: List<String>,
    val accion: Enlace,
    val tema: TemaId? = null,
    val minutos: Int,
    /** Texto del botón para marcarlo a mano (solo pasos que no se detectan solos) */
    val marcar: String? = null,
)

/** Por el id de texto del paso («clave», «primera-accion»…). */
val TEXTO_PASO: Map<String, TextoPaso> = mapOf(
    "clave" to TextoPaso(
        titulo = "Crea tu contraseña",
        porQue = "Para entrar al instante desde cualquier equipo, sin esperar un enlace por correo.",
        como = listOf(
            "Abre «Mi cuenta».",
            "Escribe una contraseña de al menos 8 caracteres y guarda.",
        ),
        accion = Enlace("Ir a Mi cuenta", "/cuenta"),
        tema = "cuenta",
        minutos = 1,
    ),
    "importar" to TextoPaso(
        titulo = "Carga tus expedientes",
        porQue = "Con los expedientes cargados, Expedita calcula alertas, días sin movimiento y la agenda de todo el estudio.",
        como = listOf(
            "Ajustes → Importar → elige el cuadro de Excel.",
            "Hoja principal: la que tiene los códigos (LA-01…). Si tienes una versión más reciente, elígela como segunda hoja.",
            "Revisa el resumen y pulsa «Importar».",
        ),
        accion = Enlace("Importar el Excel", "/ajustes?pestana=importar"),
        tema = "importar",
        minutos = 5,
    ),
    "equipo" to TextoPaso(
        titulo = "Invita a tu equipo",
        porQue = "Cada persona entra con su propio correo: así queda registrado quién hizo cada acción y cada uno ve sus pendientes.",
        como = listOf(
            "Ajustes → Equipo → correo, nombre y rol → «Invitar».",
            "Avísales que entren a Expedita con ese correo y elijan «Primera vez: crear mi contraseña».",
        ),
        accion = Enlace("Invitar", "/ajustes?pestana=equipo"),
        tema = "equipo",
        minutos = 3,
    ),
    "plazos" to TextoPaso(
        titulo = "Revisa días inhábiles y alertas",
        porQue = "Los feriados nacionales ya están cargados. Agrega los días no laborables del Poder Judicial para que los plazos salgan exactos.",
        como = listOf(
            "Ajustes → Plazos.",
            "Ajusta cuántos días sin movimiento disparan la alerta (30 por defecto).",
            "Agrega los días inhábiles que declare el Poder Judicial o tu Corte, uno por línea.",
        ),
        accion = Enlace("Abrir Plazos", "/ajustes?pestana=plazos"),
        tema = "plazos",
        minutos = 2,
        marcar = "Ya lo revisé",
    ),
    "membrete" to TextoPaso(
        titulo = "Pon el membrete del estudio",
        porQue = "Aparece arriba de cada escrito que descargues en Word.",
        como = listOf(
            "Escritos → «Membrete».",
            "Nombre del estudio, dirección, teléfono y correo, y la ciudad para la fecha.",
        ),
        accion = Enlace("Poner el membrete", "/escritos?membrete=1"),
        tema = "escritos",
        minutos = 2,
    ),
    "sinoe" to TextoPaso(
        titulo = "Conecta los avisos del SINOE",
        porQue = "Las notificaciones que llegan al Gmail del estudio entran solas, con su expediente, sin copiarlas a mano.",
        como = listOf(
            "Ajustes → SINOE → «Copiar script».",
            "En script.google.com (con el Gmail que recibe los avisos) pega el script y guarda.",
            "Elige «activar», pulsa «Ejecutar» y autoriza.",
        ),
        accion = Enlace("Conectar el SINOE", "/ajustes?pestana=sinoe"),
        tema = "sinoe",
        minutos = 3,
    ),
    "recordatorio" to TextoPaso(
        titulo = "Activa el recordatorio diario",
        porQue = "De lunes a viernes a las 8:00 llega al equipo un correo con lo vencido y lo que vence en la semana.",
        como = listOf(
            "Si ya activaste los avisos del SINOE, está activo: es el mismo script. Si no, Ajustes → Recordatorio → «Copiar script».",
            "En script.google.com (con el Gmail del estudio) pega el script y ejecuta «activar».",
            "Para probarlo, ejecuta «enviarAhora».",
        ),
        accion = Enlace("Activar el recordatorio", "/ajustes?pestana=recordatorio"),
        tema = "recordatorio",
        minutos = 5,
        marcar = "Ya lo activé",
    ),
    "drive" to TextoPaso(
        titulo = "Conecta el Drive de documentos",
        porQue = "Cada expediente muestra la carpeta de su cliente en el Drive del estudio.",
        como = listOf(
            "Ajustes → Drive → «Copiar script».",
            "Con la cuenta dueña del Drive, pega el script en script.google.com, pon el nombre de la carpeta principal, ejecuta «configurar» e implementa.",
            "Pega la URL y la clave en Expedita y pulsa «Guardar y probar».",
        ),
        accion = Enlace("Conectar el Drive", "/ajustes?pestana=drive"),
        tema = "drive",
        minutos = 10,
    ),
    "calendario" to TextoPaso(
        titulo = "Lleva la agenda a tu calendario",
        porQue = "Plazos y audiencias en Google Calendar o el iPhone, con avisos el día anterior y una hora antes.",
        como = listOf(
            "Agenda → «Suscribirse» → «Copiar».",
            "En Google Calendar: «Otros calendarios» → «+» → «Desde URL» → pega.",
        ),
        accion = Enlace("Suscribirme", "/agenda?suscribir=1"),
        tema = "calendario",
        minutos = 2,
        marcar = "Ya lo agregué",
    ),
    "primera-accion" to TextoPaso(
        titulo = "Registra tu primera acción",
        porQue = "Cada impulso registrado reinicia los días sin movimiento del expediente y queda en su historial.",
        como = listOf(
            "Pulsa «Registrar acción».",
            "Elige el expediente, el tipo y escribe el detalle. Si queda algo pendiente, anota la próxima acción con su fecha.",
        ),
        accion = Enlace("Registrar acción", "/registrar"),
        tema = "registrar",
        minutos = 1,
    ),
    "recorrido" to TextoPaso(
        titulo = "Recorre Expedita en 1 minuto",
        porQue = "Un repaso rápido de dónde está cada cosa.",
        como = listOf(
            "Pulsa «Empezar el recorrido».",
        ),
        accion = Enlace("Empezar el recorrido", "#recorrido"),
        minutos = 1,
        marcar = "Ya lo conozco",
    ),
)
