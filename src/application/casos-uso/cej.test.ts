import { describe, expect, it } from 'vitest'
import { leerFichaCej } from '@/domain/cej/leer-ficha'
import { contenedorMemoria } from '@/infrastructure/memoria/repositorios'
import { importarFichaCej } from './cej'

const NUMERO = '00456-2024-0-1801-JP-LA-02'
const mov = (n: number, fecha: string, acto: string, res: string, sumilla: string) =>
  `${n}\nFecha de Resolución:\n${fecha}\nResolución:\n${res}\nTipo de Notificación:\n\nActo:\n${acto}\nFojas:\n3\nProveido:\n${fecha}\nSumilla:\n${sumilla}\nDescripción de Usuario:\nDESCARGADO POR: PEREZ\n`
const ficha = (movs: string, numero = NUMERO) =>
  `REPORTE DE EXPEDIENTE\nExpediente N°:\t${numero}\nÓrgano Jurisdiccional:\t2° JUZGADO DE PAZ LETRADO\tDistrito Judicial:\tLIMA\nJuez:\tX\tEspecialista Legal:\tRUIZ ANA\nEstado:\tEN TRAMITE\nSumilla:\tPAGO DE BENEFICIOS\nPARTES PROCESALES\nSEGUIMIENTO DEL EXPEDIENTE\n${movs}`
const UNO = mov(2, '10/11/2026', 'AUTO', 'UNO', 'ADMITIR A TRAMITE\nla demanda; en el Acto: notifíquese')
const ESCRITO = '1\nFecha de Ingreso:\n02/11/2026\nActo:\nESCRITO\nSumilla:\nDEMANDA\n'
const DOS = mov(3, '01/12/2026', 'DECRETO', 'DOS', 'TRASLADO POR 5 DIAS')

describe('lectura de la ficha del CEJ', () => {
  it('extrae cabecera y actuaciones, e ignora el detalle de las cédulas', () => {
    const cedula = 'NOTIFICACIÓN 2026-0001-JP-LA\nDestinatario:\nPEREZ\nFecha de Resolución:\n10/11/2026\nForma de entrega:\nCASILLA\n'
    const f = leerFichaCej(ficha(UNO + cedula + ESCRITO))
    expect(f).toMatchObject({ numero: NUMERO, organo: '2° JUZGADO DE PAZ LETRADO', especialista: 'RUIZ ANA', estadoProceso: 'EN TRAMITE' })
    expect(f.movimientos).toHaveLength(2)
    expect(f.movimientos[0]).toMatchObject({ tipo: 'resolucion', fecha: '2026-11-10', acto: 'AUTO', resolucion: 'UNO', sumilla: 'ADMITIR A TRAMITE la demanda; en el Acto: notifíquese' })
    expect(f.movimientos[1]).toMatchObject({ tipo: 'ingreso', acto: 'ESCRITO', sumilla: 'DEMANDA' })
  })

  it('la huella no depende de la posición, las mayúsculas ni las tildes', () => {
    const a = leerFichaCej(ficha(UNO)).movimientos[0].huella
    const b = leerFichaCej(ficha(DOS + UNO.replace('ADMITIR A TRAMITE', 'Admitir a trámite'))).movimientos[1].huella
    expect(b).toBe(a)
  })

  it('conserva sumillas que parecen etiquetas, cédulas o números', () => {
    const s = (x: string) => leerFichaCej(ficha(mov(1, '10/11/2026', 'AUTO', 'UNO', x) + ESCRITO)).movimientos[0].sumilla
    expect(s('NOTIFICACION DILIGENCIADA')).toBe('NOTIFICACION DILIGENCIADA')
    expect(s('VISTOS\nNOTIFICACIÓN A LAS PARTES')).toBe('VISTOS NOTIFICACIÓN A LAS PARTES')
    expect(s('TENGASE PRESENTE\nPROCESO: ABREVIADO')).toBe('TENGASE PRESENTE PROCESO: ABREVIADO')
    expect(s('PAGO POR LA SUMA DE\n1500')).toBe('PAGO POR LA SUMA DE 1500')
  })

  it('un escrito sigue siendo el mismo cuando le asignan resolución', () => {
    const con = (r: string) => leerFichaCej(ficha(ESCRITO.replace('Acto:', `Resolución:\n${r}\nActo:`))).movimientos[0].huella
    expect(con('CUATRO')).toBe(con('-------'))
  })

  it('no pierde una resolución sin acto ni sumilla, y avisa si hay más páginas', () => {
    const f = leerFichaCej(ficha(`${mov(1, '10/11/2026', '', 'UNO', '')}1 2 > >>\n`))
    expect(f.movimientos).toMatchObject([{ resolucion: 'UNO' }])
    expect(f.masPaginas).toBe(true)
    expect(leerFichaCej(ficha(UNO)).masPaginas).toBe(false)
  })

  it('distingue dos actuaciones idénticas del mismo día', () => {
    const h = leerFichaCej(ficha(UNO + UNO)).movimientos.map((m) => m.huella)
    expect(new Set(h).size).toBe(2)
  })
})

describe('importar la ficha del CEJ', () => {
  const preparar = async () => {
    const c = contenedorMemoria()
    const exp = await c.expedientes.crear({ numero: NUMERO, via: 'lab-ord', estado: 'activo' })
    const leer = async (texto: string) => importarFichaCej(c, { expediente: (await c.expedientes.obtener(exp.id))!, texto, responsable: 'Ana' })
    return { c, exp, leer }
  }

  it('la primera lectura no avisa; después solo avisa de lo nuevo, una vez y sin plazo', async () => {
    const { c, exp, leer } = await preparar()
    expect(await leer(ficha(UNO + ESCRITO))).toMatchObject({ primeraLectura: true, total: 2, avisos: 0 })
    expect(await c.notificaciones.listar()).toHaveLength(0)

    const r = await leer(ficha(DOS + UNO + ESCRITO))
    expect(r).toMatchObject({ primeraLectura: false, avisos: 1 })
    expect(r.nuevos.map((m) => m.resolucion)).toEqual(['DOS'])
    const [n] = await c.notificaciones.listar()
    expect(n).toMatchObject({ expedienteId: exp.id, asunto: 'DECRETO · Res. DOS', origen: 'manual', estado: 'pendiente' })
    expect(n.origenRef).toMatch(/^cej:/)
    expect(n.vencimiento).toBeUndefined()

    expect(await leer(ficha(DOS + UNO + ESCRITO))).toMatchObject({ avisos: 0, nuevos: [] })
    expect(await c.notificaciones.listar()).toHaveLength(1)
    expect(await c.expedientes.obtener(exp.id)).toMatchObject({ fechaUltimoActo: '2026-12-01', ultimoActo: 'DECRETO · Res. DOS', ultimaRevisionCej: c.reloj.hoy() })
  })

  it('la historia de otra página se guarda sin avisar', async () => {
    const { leer } = await preparar()
    await leer(ficha(DOS))
    expect(await leer(ficha(UNO))).toMatchObject({ avisos: 0, nuevos: [{ resolucion: 'UNO' }] })
  })

  it('un escrito nuevo se detecta, pero no crea aviso', async () => {
    const { leer } = await preparar()
    await leer(ficha(UNO))
    const r = await leer(ficha(UNO + ESCRITO))
    expect(r.nuevos).toHaveLength(1)
    expect(r.avisos).toBe(0)
  })

  it('no registra nada si es otro expediente, otra página o falta el seguimiento', async () => {
    const { c, leer } = await preparar()
    await expect(leer(ficha(UNO, '00999-2024-0-1801-JP-LA-02'))).rejects.toThrow('no del')
    await expect(leer('hola')).rejects.toThrow('No se reconoce')
    await expect(leer(ficha(''))).rejects.toThrow('no trae actuaciones')
    expect(await c.acciones.listar()).toHaveLength(0)
  })
})
