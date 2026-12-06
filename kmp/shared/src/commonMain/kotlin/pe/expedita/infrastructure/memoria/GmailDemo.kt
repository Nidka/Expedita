package pe.expedita.infrastructure.memoria

import pe.expedita.application.GmailPort
import pe.expedita.application.MensajeCorreo
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** Gmail ficticio para el modo demo: un aviso del SINOE de un expediente de la semilla. */
object GmailDemo : GmailPort {
    override suspend fun mensajes(url: String, clave: String): List<MensajeCorreo> = listOf(
        MensajeCorreo(
            id = "demo-sinoe-1",
            fecha = (Clock.System.now() - 1.days).toString(),
            de = "Notificaciones SINOE <sinoe@pj.gob.pe>",
            asunto = "Notificación electrónica: Resolución N.° 7",
            texto = "Se le comunica que en su casilla electrónica se ha depositado la notificación del EXPEDIENTE N° 00456-2024-0-1801-JP-LA-02 · Resolución N.° 7 (ficticio).",
        ),
    )
}
