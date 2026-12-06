package pe.expedita.infrastructure.memoria

import pe.expedita.application.DrivePort
import pe.expedita.domain.documentos.ArchivoDrive
import pe.expedita.domain.documentos.CarpetaDrive
import pe.expedita.domain.documentos.CatalogoDrive
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private const val PDF = "application/pdf"
private const val DOC = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
private const val IMG = "image/jpeg"

private fun archivo(nombre: String, tipo: String, dias: Int) = ArchivoDrive(
    id = nombre,
    nombre = nombre,
    tipo = tipo,
    url = "https://drive.google.com/",
    actualizado = (Clock.System.now() - dias.days).toString(),
)

private fun carpeta(nombre: String, archivos: List<ArchivoDrive>, subcarpetas: List<CarpetaDrive> = emptyList()) = CarpetaDrive(
    id = nombre,
    nombre = nombre,
    url = "https://drive.google.com/",
    actualizado = Clock.System.now().toString(),
    archivos = archivos,
    subcarpetas = subcarpetas,
)

/** Drive ficticio para el modo demo (coincide con los clientes de la semilla). */
object DriveDemo : DrivePort {
    override suspend fun catalogo(url: String, clave: String, fresco: Boolean): CatalogoDrive = CatalogoDrive(
        raiz = "Clientes (demo)",
        generado = Clock.System.now().toString(),
        carpetas = listOf(
            carpeta(
                "PÉREZ MARÍA",
                listOf(archivo("DNI María Pérez.jpg", IMG, 90), archivo("Contrato de trabajo.pdf", PDF, 80)),
                listOf(
                    carpeta(
                        "01234-2025 Beneficios sociales",
                        listOf(
                            archivo("Demanda.pdf", PDF, 70),
                            archivo("Res. 01 Admisión.pdf", PDF, 55),
                            archivo("Res. 04 Traslado.pdf", PDF, 2),
                            archivo("Escrito absuelve traslado.docx", DOC, 1),
                        ),
                    ),
                ),
            ),
            carpeta("Torres Juan", listOf(archivo("Demanda asignación familiar.pdf", PDF, 300), archivo("Pedido de sentencia.docx", DOC, 10))),
            carpeta("Inversiones Norte SAC", listOf(archivo("Poder notarial.pdf", PDF, 400), archivo("Facturas impagas.pdf", PDF, 390))),
            carpeta("Cliente sin expediente", listOf(archivo("Consulta inicial.docx", DOC, 5))),
        ),
    )
}
