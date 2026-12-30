// Prueba todos los servicios juntos en esta computadora, sin tocar los publicados: npm run probar:local
import { createClient } from '@supabase/supabase-js'
import { chromium } from 'playwright-core'
import { conectar, titulo } from '../servicios/comun.mjs'
import { migrar } from '../servicios/migrar.mjs'
import { cifrar, descifrar, volcar } from '../servicios/respaldar.mjs'
import { scriptGoogle } from './google.mjs'
import { API, arrancar, compilar, servirWeb } from './pila.mjs'

let fallos = 0
const ok = (nombre, cumple, detalle) => {
  console.log(`  ${cumple ? '✔' : '✖'} ${nombre}`)
  if (!cumple) {
    fallos++
    if (detalle !== undefined) console.log('     ', typeof detalle === 'string' ? detalle.slice(0, 500) : JSON.stringify(detalle)?.slice(0, 500))
  }
}

const pila = await arrancar({ silencio: true })
let web
try {
  const { web: carpeta, worker } = await compilar()
  web = await servirWeb(carpeta, 5400, worker)
  const { sql } = pila
  const cliente = () => createClient(API, 'local', { auth: { persistSession: false } })
  const contar = async (tabla, org) => Number((await sql(`select count(*) n from ${tabla} where org_id = $1`, [org]))[0].n)

  titulo('Datos y permisos')
  const [ana, beto, nadie] = [cliente(), cliente(), cliente()]
  await ana.auth.signUp({ email: 'ana@prueba.local', password: 'clave-larga-1' })
  await beto.auth.signUp({ email: 'beto@prueba.local', password: 'clave-larga-1' })
  const org = (await ana.rpc('crear_organizacion', { p_nombre: 'Uno', p_nombre_usuario: 'Ana' })).data
  const otra = (await beto.rpc('crear_organizacion', { p_nombre: 'Dos', p_nombre_usuario: 'Beto' })).data
  const exp = await ana.from('expedientes').insert({ org_id: org, numero: '00456-2024-0-1801-JR-LA-02', via: 'lab-ord', estado: 'activo' }).select().single()
  ok('Crear estudio y expediente', org && otra && !exp.error, exp.error)
  const clave = (await ana.rpc('token_integracion', { p_org: org })).data
  ok('Otro estudio no obtiene la clave de integración', clave?.length === 64 && (await beto.rpc('token_integracion', { p_org: org })).error)
  const aviso = (n) => ({ id: `g${n}`, fecha: new Date().toISOString(), asunto: `Res. ${n}`, texto: 'Expediente 00456-2024-0-1801-JR-LA-02' })
  const envios = await Promise.all(Array.from({ length: 8 }, () => nadie.rpc('registrar_avisos_sinoe', { p_token: clave, p_avisos: Array.from({ length: 30 }, (_, i) => aviso(i)) })))
  ok('Ocho envíos a la vez no duplican avisos', envios.every((r) => !r.error) && (await contar('notificaciones', org)) === 30, envios.map((r) => r.error))
  ok('Una clave falsa se rechaza', (await nadie.rpc('registrar_avisos_sinoe', { p_token: 'x'.repeat(64), p_avisos: [] })).error?.message === 'No autorizado')
  let aisladas = true
  for (const tabla of ['expedientes', 'notificaciones', 'movimientos_cej', 'sinoe_revisiones', 'config_org', 'miembros', 'auditoria', 'modelos_escrito', 'enlaces_cliente']) {
    const suyo = await beto.from(tabla).select('org_id')
    const anonimo = await nadie.from(tabla).select('org_id')
    if (suyo.error || suyo.data.some((f) => f.org_id !== otra) || anonimo.data?.length) {
      aisladas = false
      console.log(`      ${tabla}: se ve lo de otro estudio`)
    }
  }
  ok('Cada estudio ve solo lo suyo', aisladas)
  ok('Nadie escribe en otro estudio', (await beto.from('expedientes').insert({ org_id: org, numero: '1', via: 'otra', estado: 'activo' })).error)

  titulo('Página web')
  const navegador = await chromium.launch({ channel: process.platform === 'win32' ? 'msedge' : 'chrome', headless: true })
  let codigo = ''
  let orgWeb
  try {
    const contexto = await navegador.newContext({ viewport: { width: 1200, height: 900 }, permissions: ['clipboard-read', 'clipboard-write'] })
    // Las pruebas nunca salen a los servicios de verdad
    await contexto.route((u) => u.hostname !== '127.0.0.1', (r) => r.abort())
    const p = await contexto.newPage()
    p.setDefaultTimeout(8000)
    const errores = []
    p.on('pageerror', (e) => errores.push(e.message))
    const boton = (n) => p.getByRole('button', { name: n }).first()
    const pegar = async (t) => {
      await p.evaluate((x) => navigator.clipboard.writeText(x), t)
      await boton('Pegar ficha').click()
    }
    await p.goto(web.url)
    await p.getByLabel('Correo electrónico').fill('web@prueba.local')
    await p.keyboard.press('Enter')
    await boton('Primera vez').click()
    await p.getByLabel('Crea una contraseña').fill('una-clave-larga')
    await p.getByLabel('Repítela').fill('una-clave-larga')
    await boton('Crear cuenta').click()
    await p.getByLabel('Nombre del estudio').fill('Estudio web')
    await p.getByLabel('Tu nombre').fill('Prueba')
    await boton('Crear estudio').click()
    await p.getByText('Expedientes').first().waitFor()
    orgWeb = (await sql(`select org_id from miembros where email = 'web@prueba.local'`))[0]?.org_id
    ok('Registro y estudio nuevo', orgWeb)

    await p.keyboard.press('Escape')
    await p.goto(`${web.url}/ajustes?pestana=sinoe`)
    await p.keyboard.press('Escape')
    await boton('Copiar script').click()
    await p.waitForFunction(async () => (await navigator.clipboard.readText()).includes('function activar'))
    codigo = await p.evaluate(() => navigator.clipboard.readText())
    ok('El script de Google sale con los datos del estudio', /CLAVE_ESTUDIO = '[a-f0-9]{64}'/.test(codigo) && !/__[A-Z_]+__/.test(codigo))

    await sql(`insert into expedientes (org_id, numero, via, estado) values ($1, '07890-2023-0-1601-JR-CI-03', 'civ-con', 'activo')`, [orgWeb])
    const ficha = (n, movimientos) => `Expediente N°:\t${n}\nEstado:\tEN TRAMITE\nSEGUIMIENTO DEL EXPEDIENTE\n${movimientos}`
    const primero = '1\nFecha de Resolución:\n10/11/2026\nResolución:\nUNO\nActo:\nAUTO\nSumilla:\nADMITIR LA DEMANDA\n'
    const segundo = '2\nFecha de Resolución:\n01/12/2026\nResolución:\nDOS\nActo:\nDECRETO\nSumilla:\nTRASLADO POR 5 DIAS\n'
    const NUMERO = '07890-2023-0-1601-JR-CI-03'
    const ronda = async () => {
      await p.goto(`${web.url}/ronda`)
      await p.keyboard.press('Escape')
      await boton('Empezar ronda').click()
    }
    await ronda()
    await pegar(ficha('99999-2020-0-1801-JR-LA-01', primero))
    await p.getByText('Lo que pegaste es del expediente').waitFor()
    await pegar(ficha(NUMERO, primero))
    await p.getByText('Primera lectura').waitFor()
    ok('CEJ: la primera lectura guarda sin avisar', (await contar('movimientos_cej', orgWeb)) === 1 && (await contar('notificaciones', orgWeb)) === 0)
    await sql('update expedientes set ultima_revision_cej = null where org_id = $1', [orgWeb])
    await ronda()
    await pegar(ficha(NUMERO, segundo + primero))
    await p.getByText('1 actuación nueva').waitFor()
    ok('CEJ: lo nuevo genera un aviso', (await contar('notificaciones', orgWeb)) === 1)

    // El reporte impreso (PDF) y el seguimiento en varias páginas, con la disposición real del CEJ
    const impreso = (n, dia, res) => `Fecha de Resolución:      ${dia}/12/2026                    ${n}\n                    Acto:         AUTO\nResolución:               ${res}\n                    Fojas:        1\nTipo de Notificación:                    Proveido:     ${dia}/12/2026\nSumilla:                  TENGASE PRESENTE\nDescripción de Usuario: DESCARGADO POR: X\n`
    const paginas = '          Principal     1    2      >      >>\n'
    await sql(`insert into expedientes (org_id, numero, via, estado) values ($1, '07891-2023-0-1601-JR-CI-03', 'civ-con', 'activo')`, [orgWeb])
    const otra2 = (filas) => ficha('07891-2023-0-1601-JR-CI-03', filas + paginas)
    const cej = async () => Number((await sql(`select count(*) n from notificaciones where org_id = $1 and numero = '07891-2023-0-1601-JR-CI-03'`, [orgWeb]))[0].n)
    await ronda()
    await pegar(otra2(impreso(1, '02', 'UNO')))
    await p.getByText('Primera lectura').waitFor()
    await sql(`update expedientes set ultima_revision_cej = null where org_id = $1 and numero = '07891-2023-0-1601-JR-CI-03'`, [orgWeb])
    await ronda()
    await pegar(otra2(impreso(1, '04', 'TRES')))
    await p.getByText('puede faltar algo').waitFor()
    await p.evaluate((t) => navigator.clipboard.writeText(t), otra2(impreso(2, '03', 'DOS') + impreso(3, '02', 'UNO')))
    await boton('Pegar página siguiente').click()
    await p.getByText('2 actuaciones nuevas').waitFor()
    ok('CEJ: el reporte impreso y la página 2 también avisan', (await cej()) === 2)
    await sql(`delete from expedientes where org_id = $1 and numero = '07891-2023-0-1601-JR-CI-03'`, [orgWeb])
    await sql(`delete from notificaciones where org_id = $1 and numero = '07891-2023-0-1601-JR-CI-03'`, [orgWeb])

    await p.goto(`${web.url}/bandeja`)
    await boton(/Definir plazo/).click()
    await p.getByLabel('Acto a cumplir').selectOption('civ-con:contestar-la-demanda-reconvenir')
    ok('Sin la fecha real no deja guardar el plazo', await boton('Guardar plazo').isDisabled())
    await p.getByLabel('Fecha de notificación').fill('2026-12-15')
    await boton('Guardar plazo').click()
    await p.getByText('Plazo definido').waitFor()
    const plazo = (await sql('select efecto::text, vencimiento::text from notificaciones where org_id = $1', [orgWeb]))[0]
    ok('Plazo: 30 días hábiles, vence el 1 de febrero de 2027', plazo.efecto === '2026-12-17' && plazo.vencimiento === '2027-02-01', plazo)

    // Falla solo la carga de datos: la sesión sigue siendo válida
    await contexto.route(/rest\/v1\/notificaciones/, (r) => r.fulfill({ status: 500, headers: { 'access-control-allow-origin': '*' }, body: '{"message":"prueba"}' }))
    await p.reload()
    await p.getByText('No pudimos cargar tus datos').waitFor()
    await contexto.unroute(/rest\/v1\/notificaciones/)
    await boton('Reintentar').click()
    await p.getByText('No pudimos cargar tus datos').waitFor({ state: 'detached' })
    ok('Si no cargan los datos lo dice, y se recupera', true)
    ok('Sin errores en la página', errores.length === 0, errores)
  } catch (e) {
    ok('Recorrido en el navegador', false, e.message)
  } finally {
    await navegador.close()
  }

  if (codigo && orgWeb) {
    titulo('Script de Google')
    const g = scriptGoogle(codigo)
    const antes = await contar('notificaciones', orgWeb)
    await g.llega('a', 40 * 3600e3, 'Notificación ñ «Res. 3»', 'EXPEDIENTE N° 00777-2025-0-1601-JR-LA-03')
    await g.correr('activar')
    const enviadosAlActivar = g.enviados.length
    await g.correr('activar')
    ok('Una autorización activa el SINOE y el recordatorio, sin repetirlos', g.disparadores.join() === 'recordatorioDiario,revisarSinoe', g.disparadores)
    ok('Al activar trae lo reciente sin escribir a nadie', (await contar('notificaciones', orgWeb)) === antes + 1 && enviadosAlActivar === 0)
    await g.llega('b', 1000, 'Resolución 4', '00777-2025-0-1601-JR-LA-03')
    await g.correr('revisarSinoe')
    const correos = g.enviados
    await g.correr('revisarSinoe')
    ok('Un aviso nuevo entra una vez y manda un solo correo', (await contar('notificaciones', orgWeb)) === antes + 2 && correos.length === 1 && correos[0].para === 'web@prueba.local' && g.enviados.length === 0, correos)
    await g.llega('c', 500, 'Res. 5', '00777-2025-0-1601-JR-LA-03')
    pila.estado.caida = true
    const fallo = await g.correr('revisarSinoe').then(() => false, () => true)
    pila.estado.caida = false
    await g.correr('revisarSinoe')
    ok('Si el servidor cae, el aviso no se pierde', fallo && (await contar('notificaciones', orgWeb)) === antes + 3)
    await g.correr('recordatorioDiario')
    ok('El recordatorio llega con los pendientes', g.enviados.length === 1 && g.enviados[0].htmlBody.includes('Resolución 4'), g.enviados)
    await g.correr('recordatorioDiario', { dia: '7' })
    ok('Los domingos no se envía', g.enviados.length === 0)
    await g.correr('desactivar')
    ok('«desactivar» quita todo', g.disparadores.length === 0)
    await g.cerrar()
  }

  titulo('Calendario')
  const llave = (await sql('select token_calendario t from config_org where org_id = $1', [orgWeb]))[0]?.t
  const ics = await fetch(`${web.url}/calendario/${llave}.ics`)
  ok('El .ics trae el vencimiento', ics.status === 200 && (await ics.text()).includes('20270201'))
  ok('Con una clave falsa no muestra nada', (await fetch(`${web.url}/calendario/${'a'.repeat(64)}.ics`)).status === 404)

  titulo('Respaldo y restauración')
  const origen = await conectar(pila.dbUrl)
  ok('Repetir las migraciones no cambia nada', (await migrar(origen)) === 0)
  await origen.query('drop schema supabase_migrations cascade')
  ok('Reconoce una base migrada a mano, sin historial', (await migrar(origen)) === 0)
  const copia = await volcar(origen)
  const abierto = descifrar(cifrar(Buffer.from(copia.sql), 'frase de prueba'), 'frase de prueba').toString()
  await origen.end()
  const destino = await conectar(await pila.baseNueva('copia'))
  await migrar(destino)
  await destino.query(abierto)
  const segunda = await volcar(destino)
  ok(`Lo restaurado es idéntico (${Object.values(copia.cuenta).reduce((a, b) => a + b, 0)} filas)`, segunda.sql === copia.sql, [copia.cuenta, segunda.cuenta])
  await destino.query(`insert into public.expedientes (org_id, numero, via, estado) values ('${org}', '00001-2026-0-1801-JR-LA-01', 'lab-ord', 'activo')`)
  ok('Se puede seguir trabajando sobre lo restaurado', true)
  await destino.end()
} catch (e) {
  ok('Las pruebas terminaron', false, e.stack)
} finally {
  web?.parar()
  await pila.parar()
}
console.log(fallos ? `\n✖ ${fallos} comprobaciones fallaron` : '\n✔ Todo funciona en local')
process.exit(fallos ? 1 : 0)
