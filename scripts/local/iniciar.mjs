// Expedita completa en esta computadora, con una cuenta de prueba: npm run local  (-- --kmp añade la versión Kotlin)
import { API, arrancar, compilar, servirWeb } from './pila.mjs'

const kmp = process.argv.includes('--kmp')
console.log('Preparando Expedita en local…')
const pila = await arrancar({ silencio: true })
const { web, worker, webKmp } = await compilar(kmp)
const sitios = [await servirWeb(web, 5400, worker)]
if (kmp) sitios.push(await servirWeb(webKmp, 5401, worker))

const CUENTA = { email: 'prueba@expedita.local', password: 'prueba-en-local' }
const enviar = async (ruta, dato, token) => {
  const r = await fetch(API + ruta, { method: 'POST', headers: { 'content-type': 'application/json', ...(token && { authorization: `Bearer ${token}` }) }, body: JSON.stringify(dato) })
  if (!r.ok) throw new Error(`${ruta}: ${await r.text()}`)
  const t = await r.text()
  return t ? JSON.parse(t) : null
}
const s = await enviar('/auth/v1/signup', CUENTA)
const org = await enviar('/rest/v1/rpc/crear_organizacion', { p_nombre: 'Estudio de prueba', p_nombre_usuario: 'Prueba' }, s.access_token)
await enviar('/rest/v1/expedientes', [
  { org_id: org, numero: '00456-2024-0-1801-JR-LA-02', via: 'lab-ord', estado: 'activo' },
  { org_id: org, numero: '07890-2023-0-1601-JR-CI-03', via: 'civ-con', estado: 'activo' },
], s.access_token)

console.log(`
Listo:
  Web React     ${sitios[0].url}${kmp ? `\n  Web Kotlin    ${sitios[1].url}` : ''}
  Correo        ${CUENTA.email}
  Contraseña    ${CUENTA.password}

Los datos son de mentira y se borran al cerrar. Ctrl+C para terminar.`)

let cerrando = false
for (const senal of ['SIGINT', 'SIGTERM'])
  process.on(senal, async () => {
    if (cerrando) return
    cerrando = true
    sitios.forEach((x) => x.parar())
    await pila.parar()
    process.exit(0)
  })
