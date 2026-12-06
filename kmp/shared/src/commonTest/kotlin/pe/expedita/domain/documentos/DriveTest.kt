package pe.expedita.domain.documentos

import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.plazos.ViaId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun carpeta(nombre: String, subcarpetas: List<CarpetaDrive> = emptyList()) = CarpetaDrive(
    id = nombre, nombre = nombre, url = "https://drive.google.com/$nombre", actualizado = "2026-11-01T00:00:00Z",
    archivos = emptyList(), subcarpetas = subcarpetas,
)

class SimilitudTest {
    @Test
    fun ignoraTildesMayusculasOrdenYFormasSocietarias() {
        assertEquals(1.0, similitud("María Pérez", "PEREZ MARIA"))
        assertEquals(1.0, similitud("Comercial Demo E.I.R.L.", "comercial demo"))
        assertEquals(1.0, similitud("Juan Torres Ramos", "Juan Torres"))
    }

    @Test
    fun noConfundeNombresDistintos() {
        assertEquals(0.5, similitud("María Pérez", "María Quispe"))
        assertEquals(0.0, similitud("Rosa", "Rosa Quispe"))
    }
}

class EmparejamientoDriveTest {
    private val carpetas = listOf(
        carpeta("Pérez María", listOf(carpeta("01234-2025 Beneficios sociales"))),
        carpeta("QUISPE ROSA"),
        carpeta("Inversiones Norte S.A.C."),
    )

    private fun exp(id: String, cliente: String, numero: String = "09999-2024-0-1801-JR-LA-01", driveCarpetaId: String? = null) =
        Expediente(id = id, cliente = cliente, numero = numero, via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO, driveCarpetaId = driveCarpetaId)

    @Test
    fun encuentraLaCarpetaDelCliente() {
        assertEquals("QUISPE ROSA", carpetaDeCliente(Expediente(cliente = "Rosa Quispe", numero = "x", via = ViaId.OTRA, estado = EstadoExpediente.ACTIVO), carpetas)?.nombre)
        assertNull(carpetaDeCliente(Expediente(cliente = "Cliente Inexistente", numero = "x", via = ViaId.OTRA, estado = EstadoExpediente.ACTIVO), carpetas))
    }

    @Test
    fun prefiereLaSubcarpetaConElNumeroDelExpediente() {
        assertEquals("01234-2025 Beneficios sociales", carpetaDeExpediente("01234-2025-0-1801-JR-LA-05", carpetas[0]).nombre)
        assertEquals("Pérez María", carpetaDeExpediente("05555-2023-0-1801-JR-LA-05", carpetas[0]).nombre)
    }

    @Test
    fun informaLoQueQuedoSinEmparejarYRespetaLaAsignacionManual() {
        val r = emparejar(
            listOf(
                exp("a", "María Pérez", "01234-2025-0-1801-JR-LA-05"),
                exp("b", "Nadie"),
                exp("c", "Otro nombre", driveCarpetaId = "Inversiones Norte S.A.C."),
            ),
            CatalogoDrive(raiz = "Clientes", generado = "", carpetas = carpetas),
        )
        assertEquals("01234-2025 Beneficios sociales", r.porExpediente["a"]?.nombre)
        assertEquals("Inversiones Norte S.A.C.", r.porExpediente["c"]?.nombre)
        assertEquals(listOf("b"), r.sinCarpeta.map { it.id })
        assertEquals(listOf("QUISPE ROSA"), r.carpetasSinExpediente.map { it.nombre })
    }
}
