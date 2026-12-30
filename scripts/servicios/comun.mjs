// Lo que comparten los comandos: la conexión pública (servicios.json) y las claves (.env.servicios, nunca en Git).
import { spawnSync } from 'node:child_process'
import { existsSync, readFileSync } from 'node:fs'
import path from 'node:path'

if (typeof import.meta.main !== 'boolean') {
  console.error('Estos comandos necesitan Node 24.2 o más reciente: winget install OpenJS.NodeJS.LTS')
  process.exit(1)
}

export const RAIZ = path.resolve(import.meta.dirname, '../..')
export const enRaiz = (...p) => path.join(RAIZ, ...p)
export const servicios = JSON.parse(readFileSync(enRaiz('servicios.json'), 'utf8'))

if (existsSync(enRaiz('.env.servicios'))) process.loadEnvFile(enRaiz('.env.servicios'))
export const secreto = (nombre) => (process.env[nombre] ?? '').trim()

export const bien = (t) => console.log(`  ✔ ${t}`)
export const mal = (t) => console.log(`  ✖ ${t}`)
export const aviso = (t) => console.log(`  · ${t}`)
export const titulo = (t) => console.log(`\n${t}`)

/** Termina con un mensaje claro, sin traza. */
export function salir(mensaje) {
  console.error(`\n✖ ${mensaje}`)
  process.exit(1)
}

/** Ejecuta un programa en la raíz del proyecto; si falla, se detiene todo. */
export function correr(orden, { cwd = RAIZ, env = {} } = {}) {
  console.log(`  $ ${orden}`)
  const r = spawnSync(orden, { cwd, shell: true, stdio: 'inherit', env: { ...process.env, ...env } })
  if (r.status !== 0) salir(`Falló: ${orden}`)
}

/** Conexión directa a la base. Hace falta SUPABASE_DB_URL. */
export async function conectar(url = secreto('SUPABASE_DB_URL')) {
  if (!url) salir('Falta SUPABASE_DB_URL en .env.servicios (ver .env.servicios.example).')
  const { default: pg } = await import('pg')
  const local = /@(127\.0\.0\.1|localhost)[:/]/.test(url)
  // Supabase firma su certificado con una autoridad propia que Node no conoce: la conexión va cifrada, sin verificarla
  const cliente = new pg.Client({ connectionString: url, ssl: local ? undefined : { rejectUnauthorized: false }, connectionTimeoutMillis: 15_000 })
  try {
    await cliente.connect()
  } catch (e) {
    salir(`No se pudo entrar a la base de datos: ${e.message}`)
  }
  return cliente
}
