package pe.expedita.domain.escritos

import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val exp = Expediente(
    numero = "00123-2026-0-1801-JR-LA-01", codigo = "LA-01", demandante = "Ana Ríos", demandado = "ACME S.A.C.",
    organo = "5° Juzgado de Trabajo", via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO,
)

class PlantillaTest {
    @Test
    fun rellenaConLosDatosDelExpedienteYMarcaLoQueFalta() {
        val datos = datosDeExpediente(exp, abogado = "María", hoy = d("2026-11-05"))
        val t = rellenar("{{cliente}} contra {{ demandado }} ante el {{juzgado}}; especialista {{especialista}}. {{ciudad}}, {{fecha}}", datos)
        assertEquals("Ana Ríos contra ACME S.A.C. ante el 5° Juzgado de Trabajo; especialista [ESPECIALISTA]. Lima, 5 de noviembre de 2026", t)
        assertEquals(listOf("ESPECIALISTA"), pendientes(t))
        assertEquals("DEL 5° JUZGADO DE TRABAJO", rellenar("DEL {{JUZGADO}}", datos))
    }

    @Test
    fun losModelosBaseSoloUsanVariablesConocidas() {
        val re = Regex("\\{\\{\\s*(\\w+)\\s*\\}\\}")
        for (m in MODELOS_BASE) {
            for (x in re.findAll(m.contenido)) assertTrue(VARIABLES.keys.contains(x.groupValues[1].lowercase()), x.groupValues[1])
        }
    }

    @Test
    fun fechaYNombreDeArchivo() {
        assertEquals("1 de enero de 2027", fechaEnLetras(d("2027-01-01")))
        assertEquals("Pedido de sentencia - urgente - LA-01.docx", nombreArchivo("Pedido de sentencia / urgente", exp))
        assertEquals("Escrito.docx", nombreArchivo("", null as Expediente?))
    }
}
