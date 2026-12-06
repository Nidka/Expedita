package pe.expedita.domain.plazos

import pe.expedita.testing.d
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val cal = CalendarioHabil(FERIADOS_NACIONALES)

class CalendarioHabilTest {
    @Test
    fun excluyeFinesDeSemanaYFeriados() {
        assertFalse(cal.esHabil(d("2026-10-03"))) // sábado
        assertFalse(cal.esHabil(d("2026-10-04"))) // domingo
        assertFalse(cal.esHabil(d("2026-10-08"))) // Angamos
        assertEquals("Combate de Angamos", cal.motivoInhabil(d("2026-10-08")))
        assertTrue(cal.esHabil(d("2026-10-07")))
    }

    @Test
    fun respetaDiasInhabilesConfiguradosPorElEstudio() {
        val c = CalendarioHabil(FERIADOS_NACIONALES, listOf(d("2026-10-07")))
        assertFalse(c.esHabil(d("2026-10-07")))
        assertEquals("Día inhábil", c.motivoInhabil(d("2026-10-07")))
    }

    @Test
    fun cuentaHabilesEntreFechas() {
        assertEquals(10, cal.habilesEntre(d("2026-10-05"), d("2026-10-20")))
        assertEquals(-10, cal.habilesEntre(d("2026-10-20"), d("2026-10-05")))
    }
}

class CalcularVencimientoTest {
    @Test
    fun reproduceElCasoDelTraspaso() {
        // casilla 1/10/2026, 10 días hábiles → vence 20/10/2026
        val r = calcularVencimiento(cal, d("2026-10-01"), PlazoBasico(10, UnidadPlazo.HABILES, "X"), true)
        assertEquals(d("2026-10-05"), r.efecto)
        assertEquals(d("2026-10-20"), r.vencimiento)
    }

    @Test
    fun sinCasillaElPlazoCorreDesdeElDiaSiguiente() {
        val r = calcularVencimiento(cal, d("2026-10-01"), PlazoBasico(3, UnidadPlazo.HABILES, "X"), false)
        assertEquals(d("2026-10-01"), r.efecto)
        assertEquals(d("2026-10-06"), r.vencimiento)
    }

    @Test
    fun plazosEnDiasNaturales() {
        val r = calcularVencimiento(cal, d("2026-01-01"), PlazoBasico(120, UnidadPlazo.NATURALES, "NCPP"), false)
        assertEquals(d("2026-05-01"), r.vencimiento)
    }

    @Test
    fun saltaSemanaSantaYFiestasPatrias() {
        // 2026-04-01 (miércoles) + 1 hábil → 2026-04-06 (2 y 3 abr feriados, fin de semana)
        assertEquals(d("2026-04-06"), cal.sumarHabiles(d("2026-04-01"), 1))
        assertEquals(d("2026-07-30"), cal.sumarHabiles(d("2026-07-27"), 1))
    }

    @Test
    fun detalleLegible() {
        val r = calcularVencimiento(cal, d("2026-10-01"), PlazoBasico(10, UnidadPlazo.HABILES, "CPC art. 478"), true)
        assertEquals(
            "Notificada por casilla el 2026-10-01; surte efecto el 2026-10-05 (2.º día hábil, CPC art. 155-C). " +
                "Plazo: 10 días hábiles (CPC art. 478), vence el 2026-10-20.",
            r.detalle,
        )
    }
}

class CatalogoTest {
    @Test
    fun todasLasViasTienenEtapasYLosIdsDeActoSonUnicos() {
        val ids = ACTOS.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        for (via in VIAS.values) assertTrue(via.etapas.isNotEmpty())
        assertEquals(6, actosDeVia(ViaId.LAB_ORD).size)
        assertEquals(ViaId.entries.size, VIAS.size)
    }

    @Test
    fun idsDeActoComoEnElTs() {
        assertEquals("civ-con:contestar-la-demanda-reconvenir", ACTOS.first().id)
        assertEquals("pen-ncpp:investigacion-preparatoria", buscarActo("pen-ncpp:investigacion-preparatoria")?.id)
        assertEquals(UnidadPlazo.NATURALES, buscarActo("pen-ncpp:investigacion-preparatoria")?.unidad)
        assertNull(buscarActo("no-existe"))
    }

    @Test
    fun viaPorEspecialidadTest() {
        assertEquals(ViaId.LAB_ORD, viaPorEspecialidad("LA"))
        assertEquals(ViaId.CIV_CON, viaPorEspecialidad("co"))
        assertEquals(ViaId.OTRA, viaPorEspecialidad("DC"))
    }
}

class FeriadosTest {
    @Test
    fun pascuaYSemanaSanta() {
        assertEquals(
            listOf("2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2028-04-16", "2030-04-21"),
            listOf(2024, 2025, 2026, 2027, 2028, 2030).map { domingoDePascua(it).toString() },
        )
        val f2026 = feriadosDelAnio(2026)
        assertEquals(d("2026-04-02"), f2026.first { it.nombre == "Jueves Santo" }.fecha)
        assertEquals(d("2026-04-03"), f2026.first { it.nombre == "Viernes Santo" }.fecha)
        assertEquals(16, f2026.size)
    }

    @Test
    fun cubreVariosAniosYUneSinDuplicar() {
        assertTrue(FERIADOS_NACIONALES.any { it.fecha == d("2035-12-25") })
        val extra = Feriado(d("2026-12-24"), "Día no laborable")
        val u = unirFeriados(listOf(extra), FERIADOS_NACIONALES, listOf(Feriado(d("2026-12-25"), "Navidad (repetido)")))
        assertEquals(1, u.count { it.fecha == d("2026-12-25") })
        assertEquals("Navidad", u.first { it.fecha == d("2026-12-25") }.nombre)
        assertTrue(extra in u)
    }
}
