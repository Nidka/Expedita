package pe.expedita.domain

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class AuditoriaTest {
    @Test
    fun describeAltasYBajasConLaReferenciaDelRegistro() {
        assertEquals(
            "Creó el expediente LA-04",
            describirCambio(CambioAuditado("expedientes", OperacionAuditada.INSERT, despues = buildJsonObject { put("codigo", "LA-04"); put("numero", "x") })),
        )
        assertEquals(
            "Eliminó una acción Escrito de impulso",
            describirCambio(CambioAuditado("acciones", OperacionAuditada.DELETE, antes = buildJsonObject { put("tipo", "Escrito de impulso") })),
        )
    }

    @Test
    fun listaSoloLosCamposQueCambiaronEnLenguajeDelEstudio() {
        val r = describirCambio(
            CambioAuditado(
                "expedientes",
                OperacionAuditada.UPDATE,
                antes = buildJsonObject { put("codigo", "LA-04"); put("etapa", "Postulatoria"); put("notas", JsonNull); put("actualizado_en", "1") },
                despues = buildJsonObject { put("codigo", "LA-04"); put("etapa", "Sentencia"); put("notas", "x"); put("actualizado_en", "2") },
            ),
        )
        assertEquals("Editó el expediente LA-04: etapa, notas", r)
    }

    @Test
    fun ignoraMarcasDeTiempoAutomaticas() {
        assertEquals(
            emptyList(),
            camposCambiados(buildJsonObject { put("actualizado_en", "a") }, buildJsonObject { put("actualizado_en", "b") }),
        )
    }
}
