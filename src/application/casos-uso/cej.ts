import { PREFIJO_CEJ, type Expediente, type MovimientoCej } from '@/domain/entidades'
import { leerFichaCej, tituloMovimiento } from '@/domain/cej/leer-ficha'
import type { Cambios } from '../ports'
import type { Contenedor } from '../contenedor'
import { registrarAccion } from './acciones'

export interface ResultadoCej {
  /** Primera vez que se lee este expediente: se guarda como punto de partida, sin avisos */
  primeraLectura: boolean
  total: number
  nuevos: MovimientoCej[]
  /** Avisos creados en la bandeja (solo actos del juzgado) */
  avisos: number
  /** El expediente tiene más páginas de seguimiento que la copiada */
  masPaginas: boolean
  /** Todo lo copiado era nuevo y hay más páginas: en la siguiente puede haber más actuaciones sin leer */
  puedeFaltar: boolean
}

/** Suma la página siguiente del seguimiento a lo ya leído en esta revisión. */
export function sumarPagina(antes: ResultadoCej, pagina: ResultadoCej): ResultadoCej {
  return { ...pagina, nuevos: [...antes.nuevos, ...pagina.nuevos], avisos: antes.avisos + pagina.avisos }
}

/**
 * Compara la ficha copiada del CEJ con lo ya guardado y registra lo nuevo: aviso en la bandeja,
 * datos del expediente y constancia de la revisión.
 *
 * El aviso queda SIN plazo a propósito: el plazo corre desde la notificación, no desde que la
 * resolución aparece en el CEJ. Lo define el abogado con la fecha de la cédula o de la casilla.
 */
export async function importarFichaCej(c: Contenedor, cmd: { expediente: Expediente; texto: string; responsable: string }): Promise<ResultadoCej> {
  const { expediente: exp } = cmd
  const ficha = leerFichaCej(cmd.texto)
  if (!ficha.numero) throw new Error('No se reconoce una ficha del CEJ. Abre el detalle del expediente, copia toda la página y pégala aquí.')
  if (ficha.numero !== exp.numero) throw new Error(`Lo que pegaste es del expediente ${ficha.numero}, no del ${exp.numero}.`)
  // Sin actuaciones no se puede afirmar «sin novedad»: se copió otra pantalla o cambió el formato
  if (!ficha.movimientos.length) throw new Error('La ficha no trae actuaciones. Copia la página de detalle completa, con el seguimiento del expediente.')

  const guardados = await c.movimientosCej.delExpediente(exp.id)
  const conocidas = new Set(guardados.map((m) => m.huella))
  const primeraLectura = guardados.length === 0
  const porGuardar = ficha.movimientos.filter((m) => !conocidas.has(m.huella))
  // Lo anterior a todo lo conocido es historia de otra página del seguimiento, no una novedad
  const desde = guardados.reduce((min, m) => (m.fecha < min ? m.fecha : min), guardados[0]?.fecha ?? '')
  const hoy = c.reloj.hoy()

  // Primero los avisos y al final los movimientos: si algo falla a medias, al repetir no se pierde ninguno.
  let avisos = 0
  if (!primeraLectura) {
    for (const m of porGuardar.filter((x) => x.tipo === 'resolucion' && x.fecha >= desde).reverse()) {
      try {
        await c.notificaciones.crear({
          expedienteId: exp.id,
          numero: exp.numero,
          asunto: tituloMovimiento(m),
          recibido: hoy,
          casilla: true,
          resumen: m.sumilla,
          estado: 'pendiente',
          // La app Kotlin comparte la base y no conoce otros orígenes: el CEJ se reconoce por la referencia
          origen: 'manual',
          origenRef: `${PREFIJO_CEJ}${exp.id}:${m.huella}`,
        })
        avisos++
      } catch (e) {
        // Ya lo registró otro miembro, o un intento anterior que quedó a medias
        if (!/duplicate key|ya existe|unique/i.test((e as Error).message)) throw e
      }
    }
  }

  const ultimo = ficha.movimientos[0]
  const cambios: Cambios<Expediente> = {}
  if (!exp.organo && ficha.organo) cambios.organo = ficha.organo
  if (!exp.especialista && ficha.especialista) cambios.especialista = ficha.especialista
  if (!exp.estadoProceso && ficha.estadoProceso) cambios.estadoProceso = ficha.estadoProceso
  if (!exp.fechaUltimoActo || ultimo.fecha > exp.fechaUltimoActo) {
    cambios.fechaUltimoActo = ultimo.fecha
    cambios.ultimoActo = tituloMovimiento(ultimo)
  }
  if (Object.keys(cambios).length) await c.expedientes.actualizar(exp.id, cambios)

  const n = porGuardar.length
  await registrarAccion(c, {
    expedienteId: exp.id,
    fecha: hoy,
    tipo: 'Revisión en CEJ',
    descripcion: primeraLectura
      ? `Revisión en CEJ: primera lectura, ${n} actuaciones.`
      : n
        ? `Revisión en CEJ: ${n === 1 ? '1 actuación nueva' : `${n} actuaciones nuevas`}: ${porGuardar.slice(0, 3).map(tituloMovimiento).join('; ')}${n > 3 ? '…' : ''}`
        : 'Revisión en CEJ: sin novedad.',
    responsable: cmd.responsable,
    origen: 'cej',
    // Que haya algo nuevo no significa que sea lo que se esperaba: eso lo decide una persona
    cumplirProximas: false,
  })

  const nuevos = n ? await c.movimientosCej.guardar(exp.id, porGuardar) : []
  return { primeraLectura, total: ficha.movimientos.length, nuevos, avisos, masPaginas: ficha.masPaginas, puedeFaltar: !primeraLectura && ficha.masPaginas && n === ficha.movimientos.length }
}
