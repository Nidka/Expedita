package pe.expedita.application.casosuso

import kotlinx.coroutines.CancellationException
import pe.expedita.application.Cambios
import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Expediente
import pe.expedita.domain.MovimientoCej
import pe.expedita.domain.Notificacion
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.OrigenNotificacion
import pe.expedita.domain.PREFIJO_CEJ
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.TipoMovimientoCej
import pe.expedita.domain.cej.leerFichaCej
import pe.expedita.domain.cej.tituloMovimiento

data class ResultadoCej(
    /** Primera vez que se lee este expediente: se guarda como punto de partida, sin avisos */
    val primeraLectura: Boolean,
    val total: Int,
    val nuevos: List<MovimientoCej>,
    /** Avisos creados en la bandeja (solo actos del juzgado) */
    val avisos: Int,
    /** El expediente tiene más páginas de seguimiento que la copiada */
    val masPaginas: Boolean,
    /** Todo lo copiado era nuevo y hay más páginas: en la siguiente puede haber más actuaciones sin leer */
    val puedeFaltar: Boolean = false,
) {
    /** Suma la página siguiente del seguimiento a lo ya leído en esta revisión. */
    fun sumarPagina(pagina: ResultadoCej) = pagina.copy(nuevos = nuevos + pagina.nuevos, avisos = avisos + pagina.avisos)
}

/**
 * Compara la ficha copiada del CEJ con lo ya guardado y registra lo nuevo: aviso en la bandeja,
 * datos del expediente y constancia de la revisión.
 *
 * El aviso queda SIN plazo a propósito: el plazo corre desde la notificación, no desde que la
 * resolución aparece en el CEJ. Lo define el abogado con la fecha de la cédula o de la casilla.
 */
suspend fun importarFichaCej(c: Contenedor, exp: Expediente, texto: String, responsable: String): ResultadoCej {
    val ficha = leerFichaCej(texto)
    if (ficha.numero == null) throw ErrorDeNegocio("No se reconoce una ficha del CEJ. Abre el detalle del expediente, copia toda la página y pégala aquí.")
    if (ficha.numero != exp.numero) throw ErrorDeNegocio("Lo que pegaste es del expediente ${ficha.numero}, no del ${exp.numero}.")
    // Sin actuaciones no se puede afirmar «sin novedad»: se copió otra pantalla o cambió el formato
    if (ficha.movimientos.isEmpty()) throw ErrorDeNegocio("La ficha no trae actuaciones. Copia la página de detalle completa, con el seguimiento del expediente.")

    val guardados = c.movimientosCej.delExpediente(exp.id)
    val conocidas = guardados.mapTo(HashSet()) { it.huella }
    val primeraLectura = guardados.isEmpty()
    val porGuardar = ficha.movimientos.filter { it.huella !in conocidas }
    // Lo anterior a todo lo conocido es historia de otra página del seguimiento, no una novedad
    val desde = guardados.minOfOrNull { it.fecha }
    val hoy = c.reloj.hoy()

    // Primero los avisos y al final los movimientos: si algo falla a medias, al repetir no se pierde ninguno.
    var avisos = 0
    if (desde != null) {
        for (m in porGuardar.asReversed()) {
            if (m.tipo != TipoMovimientoCej.RESOLUCION || m.fecha < desde) continue
            try {
                c.notificaciones.crear(
                    Notificacion(
                        expedienteId = exp.id,
                        numero = exp.numero,
                        asunto = tituloMovimiento(m.tipo, m.acto, m.resolucion),
                        recibido = hoy,
                        casilla = true,
                        resumen = m.sumilla,
                        estado = EstadoNotificacion.PENDIENTE,
                        // Las versiones ya instaladas no conocen otros orígenes: el CEJ se reconoce por la referencia
                        origen = OrigenNotificacion.MANUAL,
                        origenRef = "$PREFIJO_CEJ${exp.id}:${m.huella}",
                    ),
                )
                avisos++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Ya lo registró otro miembro, o un intento anterior que quedó a medias
                if (!RE_DUPLICADO.containsMatchIn(e.message ?: "")) throw e
            }
        }
    }

    val ultimo = ficha.movimientos.first()
    val cambios = Cambios<Expediente>()
    if (exp.organo.isNullOrEmpty() && ficha.organo != null) cambios.fijar("organo", ficha.organo)
    if (exp.especialista.isNullOrEmpty() && ficha.especialista != null) cambios.fijar("especialista", ficha.especialista)
    if (exp.estadoProceso.isNullOrEmpty() && ficha.estadoProceso != null) cambios.fijar("estado_proceso", ficha.estadoProceso)
    if (exp.fechaUltimoActo.let { it == null || ultimo.fecha > it }) {
        cambios.fijar("fecha_ultimo_acto", ultimo.fecha)
        cambios.fijar("ultimo_acto", tituloMovimiento(ultimo.tipo, ultimo.acto, ultimo.resolucion))
    }
    if (!cambios.estaVacio()) c.expedientes.actualizar(exp.id, cambios)

    val n = porGuardar.size
    registrarAccion(
        c,
        RegistrarAccionCmd(
            expedienteId = exp.id,
            fecha = hoy,
            tipo = TipoAccion.REVISION_EN_CEJ,
            descripcion = when {
                primeraLectura -> "Revisión en CEJ: primera lectura, $n actuaciones."
                n == 0 -> "Revisión en CEJ: sin novedad."
                else -> "Revisión en CEJ: ${if (n == 1) "1 actuación nueva" else "$n actuaciones nuevas"}: " +
                    porGuardar.take(3).joinToString("; ") { tituloMovimiento(it.tipo, it.acto, it.resolucion) } + if (n > 3) "…" else ""
            },
            responsable = responsable,
            origen = OrigenAccion.CEJ,
            // Que haya algo nuevo no significa que sea lo que se esperaba: eso lo decide una persona
            cumplirProximas = false,
        ),
    )

    val nuevos = if (n > 0) c.movimientosCej.guardar(exp.id, porGuardar) else emptyList()
    return ResultadoCej(primeraLectura, ficha.movimientos.size, nuevos, avisos, ficha.masPaginas, puedeFaltar = !primeraLectura && ficha.masPaginas && n == ficha.movimientos.size)
}
