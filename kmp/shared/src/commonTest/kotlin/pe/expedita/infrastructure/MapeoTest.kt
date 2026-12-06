package pe.expedita.infrastructure

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pe.expedita.application.Cambios
import pe.expedita.domain.*
import pe.expedita.domain.plazos.ViaId
import pe.expedita.infrastructure.supabase.aFila
import pe.expedita.infrastructure.supabase.aFilaCambios
import pe.expedita.infrastructure.supabase.deFila
import pe.expedita.infrastructure.supabase.traducirError
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MapeoTest {
    @Test
    fun alInsertarOmiteLosValoresPorDefectoYUsaSnakeCase() {
        val fila = aFila(
            Expediente.serializer(),
            Expediente(numero = "1", via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO, montoPetitorio = 10.0, fechaUltimoActo = d("2026-01-02")),
        )
        assertEquals(setOf("numero", "via", "estado", "monto_petitorio", "fecha_ultimo_acto"), fila.keys)
        assertEquals(JsonPrimitive("2026-01-02"), fila["fecha_ultimo_acto"])
        assertFalse("id" in fila)
    }

    @Test
    fun alActualizarUnVacioOUnNuloBorranElValor() {
        val c = Cambios<Expediente>().fijar("notas", "").fijar("cliente", null as String?).fijar("etapa", "Sentencia")
        val fila = aFilaCambios(c)
        assertEquals(JsonNull, fila["notas"])
        assertEquals(JsonNull, fila["cliente"])
        assertEquals(JsonPrimitive("Sentencia"), fila["etapa"])
    }

    @Test
    fun alLeerDescartaNulosRecortaLaHoraYConvierteMontos() {
        val a = deFila(
            Audiencia.serializer(),
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive("a1"), "expediente_id" to JsonPrimitive("e1"), "tipo" to JsonPrimitive("Juzgamiento"),
                    "fecha" to JsonPrimitive("2026-11-10"), "hora" to JsonPrimitive("09:30:00"), "modalidad" to JsonPrimitive("virtual"),
                    "estado" to JsonPrimitive("programada"), "lugar" to JsonNull,
                ),
            ),
        )
        assertEquals("09:30", a.hora)
        assertEquals(null, a.lugar)
        val e = deFila(
            Expediente.serializer(),
            JsonObject(
                mapOf(
                    "numero" to JsonPrimitive("1"), "via" to JsonPrimitive("civ-con"), "estado" to JsonPrimitive("activo"),
                    "monto_petitorio" to JsonPrimitive("1500.50"), "columna_nueva" to JsonPrimitive("x"),
                ),
            ),
        )
        assertEquals(1500.5, e.montoPetitorio)
    }

    @Test
    fun traduceLosErroresConocidos() {
        assertEquals("Ya existe un expediente con ese número.", traducirError("duplicate key value violates unique constraint \"x_numero_key\""))
        assertEquals("Correo o contraseña incorrectos.", traducirError("Invalid login credentials"))
        assertEquals("No tienes permiso para esta operación.", traducirError("new row violates row-level security policy"))
        assertEquals("otro", traducirError("otro"))
    }
}
