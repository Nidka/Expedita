package pe.expedita.application.casosuso

import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.TipoMovimientoCej
import pe.expedita.domain.cej.leerFichaCej
import pe.expedita.domain.esAvisoCej
import pe.expedita.domain.plazos.ViaId
import pe.expedita.testing.contenedorMemoria
import pe.expedita.testing.d
import pe.expedita.testing.ejecutar
import pe.expedita.testing.prueba
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val NUMERO = "00456-2024-0-1801-JP-LA-02"

private fun mov(n: Int, fecha: String, acto: String, res: String, sumilla: String) =
    "$n\nFecha de Resolución:\n$fecha\nResolución:\n$res\nTipo de Notificación:\n\nActo:\n$acto\nFojas:\n3\nProveido:\n$fecha\nSumilla:\n$sumilla\nDescripción de Usuario:\nDESCARGADO POR: PEREZ\n"

private fun ficha(movs: String, numero: String = NUMERO) =
    "REPORTE DE EXPEDIENTE\nExpediente N°:\t$numero\nÓrgano Jurisdiccional:\t2° JUZGADO DE PAZ LETRADO\tDistrito Judicial:\tLIMA\nJuez:\tX\tEspecialista Legal:\tRUIZ ANA\n" +
        "Estado:\tEN TRAMITE\nSumilla:\tPAGO DE BENEFICIOS\nPARTES PROCESALES\nSEGUIMIENTO DEL EXPEDIENTE\n$movs"

private val UNO = mov(2, "10/11/2026", "AUTO", "UNO", "ADMITIR A TRAMITE\nla demanda; en el Acto: notifíquese")
private val DOS = mov(3, "01/12/2026", "DECRETO", "DOS", "TRASLADO POR 5 DIAS")
private const val ESCRITO = "1\nFecha de Ingreso:\n02/11/2026\nActo:\nESCRITO\nSumilla:\nDEMANDA\n"

class CejTest {
    @Test
    fun extraeCabeceraYActuacionesEIgnoraElDetalleDeLasCedulas() {
        val cedula = "NOTIFICACIÓN 2026-0001-JP-LA\nDestinatario:\nPEREZ\nFecha de Resolución:\n10/11/2026\nForma de entrega:\nCASILLA\n"
        val f = leerFichaCej(ficha(UNO + cedula + ESCRITO).replace("\n", "\r\n"))
        assertEquals(NUMERO, f.numero)
        assertEquals("2° JUZGADO DE PAZ LETRADO", f.organo)
        assertEquals("RUIZ ANA", f.especialista)
        assertEquals("EN TRAMITE", f.estadoProceso)
        assertEquals(2, f.movimientos.size)
        val (auto, escrito) = f.movimientos
        assertEquals(d("2026-11-10"), auto.fecha)
        assertEquals("AUTO", auto.acto)
        assertEquals("UNO", auto.resolucion)
        assertEquals("ADMITIR A TRAMITE la demanda; en el Acto: notifíquese", auto.sumilla)
        assertEquals(TipoMovimientoCej.INGRESO, escrito.tipo)
    }

    /** Ambas apps comparten la base: si las huellas difieren, todo se avisaría de nuevo al cambiar de una a otra. */
    @Test
    fun lasHuellasSonLasMismasQueEnLaWebReact() {
        val t = "Expediente N°:\t$NUMERO\nSEGUIMIENTO DEL EXPEDIENTE\n1\nFecha de Resolución:\n01/12/2026\nResolución:\nDOS\nActo:\nDECRETO\nSumilla:\nSEÑÁLESE N.° 5 DÍAS\n" +
            "2\nFecha de Ingreso:\n02/11/2026\nActo:\nESCRITO\nSumilla:\nDEMANDA\n"
        assertEquals(listOf("1np8na6st9f", "1leb436pf0n"), leerFichaCej(t).movimientos.map { it.huella })
    }

    @Test
    fun laHuellaIgnoraPosicionMayusculasYTildesPeroDistingueRepetidas() {
        val a = leerFichaCej(ficha(UNO)).movimientos[0].huella
        val b = leerFichaCej(ficha(DOS + UNO.replace("ADMITIR A TRAMITE", "Admitir a trámite"))).movimientos[1].huella
        assertEquals(a, b)
        assertEquals(2, leerFichaCej(ficha(UNO + UNO)).movimientos.map { it.huella }.toSet().size)
    }

    /** Disposición tomada de reportes reales del CEJ, con datos inventados */
    @Test
    fun leeIgualElReporteImpresoConColumnasYEtiquetasPartidas() {
        val impreso = listOf(
            "REPORTE DE EXPEDIENTE",
            "Expediente N°:        00456-2024-0-1801-JP-LA-02",
            "Órgano",
            "2° JUZGADO DE PAZ LETRADO                    Distrito Judicial:    LIMA",
            "Jurisdiccional:",
            "Juez:                 SOTO LUIS                    Especialista Legal: RUIZ ANA",
            "Materia(s):           PAGO DE BENEFICIOS Estado:               EN TRAMITE",
            "Sumilla:              DEMANDA",
            "PARTES PROCESALES",
            "SEGUIMIENTO DEL EXPEDIENTE",
            "                    Principal     1    2    3      4     >      >>",
            "Fecha de Resolución:      01/12/2026                                        1",
            "                    Acto:         DECRETO",
            "Resolución:               DOS",
            "                    Fojas:        1",
            "Tipo de Notificación:                    Proveido:     01/12/2026",
            "Sumilla:                  TRASLADO POR 5 DIAS",
            "Descripción de Usuario: DESCARGADO POR: RUIZ ANA",
            "                    DESCARGAR",
            "NOTIFICACIÓN 2026-0446650-JP-LA",
            "Destinatario:             Anexo(s):          MÁS DETALLES",
            "PEREZ                     RESOLUCION DOS",
            "Fecha de envio:           Forma de entrega:",
            "02/12/2026 08:08",
            "Fecha de Ingreso:         22/11/2026 19:40                                        2",
            "                    Acto:         ESCRITO",
            "Resolución: Folios:       26",
            "Tipo de Notificación: Proveido:     No Proveido",
            "Sumilla:                  ADJUNTA ANEXOS FOLIOS: 20",
            "Descripción de Usuario: INGRESADO POR:USUARIO DE MESA DE PARTES WEB",
            "                    Los escritos no se pueden visualizar por este medio.",
            "Fecha de Resolución:      10/11/2026                                        3",
            "                    Acto:",
            "Resolución:               UNO",
            "Sumilla:",
            "                    Principal     1    2    3      4     >      >>",
        ).joinToString("\n")
        val f = leerFichaCej(impreso)
        assertEquals(listOf<String?>(NUMERO, "2° JUZGADO DE PAZ LETRADO", "RUIZ ANA", "EN TRAMITE"), listOf(f.numero, f.organo, f.especialista, f.estadoProceso))
        assertTrue(f.masPaginas)
        assertEquals(
            listOf<List<String?>>(
                listOf("2026-12-01", "DECRETO", "DOS", "TRASLADO POR 5 DIAS"),
                listOf("2026-11-22", "ESCRITO", null, "ADJUNTA ANEXOS FOLIOS: 20"),
                listOf("2026-11-10", null, "UNO", null),
            ),
            f.movimientos.map { listOf(it.fecha.toString(), it.acto, it.resolucion, it.sumilla) },
        )
        assertEquals(leerFichaCej(ficha(DOS)).movimientos[0].huella, f.movimientos[0].huella)
        // Según el visor de PDF, las columnas quedan a un espacio y las páginas se separan con \f
        assertEquals(f, leerFichaCej(impreso.replace(Regex(" +"), " ").replace("\nSumilla: TRASLADO", "\u000cSumilla: TRASLADO")))
    }

    @Test
    fun conservaSumillasQueParecenEtiquetasCedulasONumeros() {
        fun s(x: String) = leerFichaCej(ficha(mov(1, "10/11/2026", "AUTO", "UNO", x) + ESCRITO)).movimientos[0].sumilla
        assertEquals("NOTIFICACION DILIGENCIADA", s("NOTIFICACION DILIGENCIADA"))
        assertEquals("VISTOS NOTIFICACIÓN A LAS PARTES", s("VISTOS\nNOTIFICACIÓN A LAS PARTES"))
        assertEquals("TENGASE PRESENTE PROCESO: ABREVIADO", s("TENGASE PRESENTE\nPROCESO: ABREVIADO"))
        assertEquals("PAGO POR LA SUMA DE 1500", s("PAGO POR LA SUMA DE\n1500"))
    }

    @Test
    fun unEscritoSigueSiendoElMismoCuandoLeAsignanResolucion() {
        fun con(r: String) = leerFichaCej(ficha(ESCRITO.replace("Acto:", "Resolución:\n$r\nActo:"))).movimientos[0].huella
        assertEquals(con("-------"), con("CUATRO"))
    }

    @Test
    fun noPierdeUnaResolucionSinActoNiSumillaYAvisaSiHayMasPaginas() {
        val f = leerFichaCej(ficha(mov(1, "10/11/2026", "", "UNO", "") + "1 2 > >>\n"))
        assertEquals(listOf<String?>("UNO"), f.movimientos.map { it.resolucion })
        assertTrue(f.masPaginas)
        assertTrue(!leerFichaCej(ficha(UNO)).masPaginas)
    }

    @Test
    fun laHistoriaDeOtraPaginaSeGuardaSinAvisar() = prueba {
        val (_, leer) = preparar()
        leer(ficha(DOS))
        val r = leer(ficha(UNO))
        assertEquals(0, r.avisos)
        assertEquals(1, r.nuevos.size)
    }

    private suspend fun preparar(): Pair<Contenedor, suspend (String) -> ResultadoCej> {
        val c = contenedorMemoria()
        val id = c.expedientes.crear(Expediente(numero = NUMERO, via = ViaId.LAB_ORD, estado = EstadoExpediente.ACTIVO)).id
        return c to { t -> importarFichaCej(c, c.expedientes.obtener(id)!!, t, "Ana") }
    }

    @Test
    fun laPrimeraLecturaNoAvisaYDespuesSoloAvisaDeLoNuevoUnaVezYSinPlazo() = prueba {
        val (c, leer) = preparar()
        val r1 = leer(ficha(UNO + ESCRITO))
        assertTrue(r1.primeraLectura)
        assertEquals(2, r1.total)
        assertEquals(0, c.notificaciones.listar().size)

        val r2 = leer(ficha(DOS + UNO + ESCRITO))
        assertEquals(1, r2.avisos)
        assertEquals(listOf<String?>("DOS"), r2.nuevos.map { it.resolucion })
        val n = c.notificaciones.listar().single()
        assertEquals("DECRETO · Res. DOS", n.asunto)
        assertEquals(OrigenNotificacion.MANUAL, n.origen)
        assertTrue(n.esAvisoCej)
        assertNull(n.vencimiento)
        assertNull(n.efecto)

        val r3 = leer(ficha(DOS + UNO + ESCRITO))
        assertEquals(0, r3.avisos)
        assertEquals(0, r3.nuevos.size)
        assertEquals(1, c.notificaciones.listar().size)
        val exp = c.expedientes.listar().single()
        assertEquals(d("2026-12-01"), exp.fechaUltimoActo)
        assertEquals("DECRETO · Res. DOS", exp.ultimoActo)
        assertEquals(c.reloj.hoy(), exp.ultimaRevisionCej)
    }

    @Test
    fun unEscritoNuevoSeDetectaPeroNoCreaAviso() = prueba {
        val (_, leer) = preparar()
        leer(ficha(UNO))
        val r = leer(ficha(UNO + ESCRITO))
        assertEquals(1, r.nuevos.size)
        assertEquals(0, r.avisos)
    }

    @Test
    fun siTodoLoCopiadoEsNuevoPideLaPaginaSiguienteYAvisaTambienDeLoQueTrae() = prueba {
        val (c, leer) = preparar()
        val tres = mov(4, "15/12/2026", "AUTO", "TRES", "CITA A AUDIENCIA")
        val paginas = "Principal 1 2 > >>\n"
        assertEquals(false, leer(ficha(UNO + paginas)).puedeFaltar)
        val primera = leer(ficha(tres + paginas))
        assertTrue(primera.puedeFaltar)
        val total = primera.sumarPagina(leer(ficha(DOS + UNO + paginas)))
        assertEquals(listOf<String?>("TRES", "DOS"), total.nuevos.map { it.resolucion })
        assertEquals(2, total.avisos)
        assertEquals(false, total.puedeFaltar)
        assertEquals(2, c.notificaciones.listar().size)
    }

    @Test
    fun noRegistraNadaSiEsOtroExpedienteOtraPaginaOFaltaElSeguimiento() = prueba {
        val (c, leer) = preparar()
        for (t in listOf(ficha(UNO, "00999-2024-0-1801-JP-LA-02"), "hola", ficha(""))) assertFailsWith<ErrorDeNegocio> { ejecutar { leer(t) } }
        assertEquals(0, c.acciones.listar().size)
    }
}
