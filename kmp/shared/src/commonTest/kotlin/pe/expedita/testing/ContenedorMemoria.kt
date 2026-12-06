package pe.expedita.testing

import kotlinx.datetime.LocalDate
import pe.expedita.application.*
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.documentos.CatalogoDrive
import pe.expedita.infrastructure.memoria.OpcionesMemoria
import pe.expedita.infrastructure.memoria.contenedorMemoria as contenedorMemoriaInfra

/**
 * Contenedor en memoria para las pruebas (equivale a `contenedorMemoria()` del TS): reutiliza los
 * adaptadores de `pe.expedita.infrastructure.memoria` con reloj, ids y marcas de tiempo deterministas
 * y sin persistencia. Excel, Drive y Gmail quedan vacíos.
 */
private const val AHORA = "2026-11-05T12:00:00Z"

fun contenedorMemoria(hoy: LocalDate = LocalDate(2026, 11, 5)): Contenedor {
    var secuencia = 0
    return contenedorMemoriaInfra(
        OpcionesMemoria(
            reloj = object : Reloj {
                override fun hoy(): LocalDate = hoy
            },
            ahora = { AHORA },
            nuevoId = { "id-${++secuencia}" },
            config = ConfigOrg(orgId = "org-demo", diasSinMovimiento = 30, ciudad = "Lima"),
        ),
    ).copy(
        excel = object : LectorExcel {
            override suspend fun leerHoja(archivo: ByteArray, hoja: String): List<Map<String, Any?>> = throw UnsupportedOperationException()
            override suspend fun hojas(archivo: ByteArray): List<String> = emptyList()
        },
        drive = object : DrivePort {
            override suspend fun catalogo(url: String, clave: String, fresco: Boolean): CatalogoDrive = CatalogoDrive("", "", emptyList())
        },
        gmail = object : GmailPort {
            override suspend fun mensajes(url: String, clave: String): List<MensajeCorreo> = emptyList()
        },
    )
}
