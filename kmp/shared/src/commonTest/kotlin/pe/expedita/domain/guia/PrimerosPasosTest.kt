package pe.expedita.domain.guia

import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val base = EstadoParaGuia(
    esAdmin = true, expedientes = 0, miembros = 1, invitaciones = 0, accionesPropias = 0, claveDefinida = false,
    config = ConfigGuia(), marcados = emptySet(),
)

class PrimerosPasosTest {
    @Test
    fun unEstudioNuevoEmpiezaPorLaContrasenaYLuegoPorImportar() {
        val pasos = pasosDeLaGuia(base)
        assertEquals(0, progreso(pasos).hechos)
        assertFalse(progreso(pasos).completo)
        assertEquals(PasoId.CLAVE, siguientePaso(pasos)?.id)
        assertEquals(PasoId.IMPORTAR, siguientePaso(pasosDeLaGuia(base.copy(claveDefinida = true)))?.id)
    }

    @Test
    fun detectaLoHechoEnLosDatosYRespetaLoMarcadoAMano() {
        val pasos = pasosDeLaGuia(
            base.copy(
                claveDefinida = true, expedientes = 181, invitaciones = 3, accionesPropias = 1,
                config = ConfigGuia(membreteTitulo = "Estudio"), marcados = setOf("plazos"),
            ),
        )
        val hecho = pasos.associate { it.id to it.hecho }
        assertEquals(true, hecho[PasoId.IMPORTAR])
        assertEquals(true, hecho[PasoId.EQUIPO])
        assertEquals(true, hecho[PasoId.MEMBRETE])
        assertEquals(true, hecho[PasoId.PLAZOS])
        assertEquals(false, hecho[PasoId.SINOE])
        // Lo que falta es opcional: la guía queda completa
        assertTrue(progreso(pasos).completo)
        assertEquals(true, siguientePaso(pasos)?.opcional)
    }

    @Test
    fun unAbogadoVeSoloSusPasos() {
        assertEquals(
            listOf("clave", "calendario", "primera-accion", "recorrido"),
            pasosDeLaGuia(base.copy(esAdmin = false)).map { it.id.id },
        )
    }

    @Test
    fun diasInhabilesConfiguradosMarcanPlazos() {
        val p = pasosDeLaGuia(base.copy(config = ConfigGuia(diasInhabiles = listOf(d("2026-12-24"))))).first { it.id == PasoId.PLAZOS }
        assertTrue(p.hecho)
        assertTrue(p.automatico)
    }
}
