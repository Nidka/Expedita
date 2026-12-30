// Supabase en miniatura, sin Docker: PostgreSQL y PostgREST de verdad más un acceso (Auth) mínimo.
// No imita Realtime, los correos ni las funciones: eso solo se puede probar en Supabase.
import { spawn, spawnSync } from 'node:child_process'
import { createHash, randomUUID } from 'node:crypto'
import { existsSync, mkdirSync, openSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import http from 'node:http'
import path from 'node:path'
import EmbeddedPostgres from 'embedded-postgres'
import { jwtVerify, SignJWT } from 'jose'
import pg from 'pg'
import { salir } from '../servicios/comun.mjs'
import { migrar } from '../servicios/migrar.mjs'

const AQUI = import.meta.dirname
const DATOS = path.join(AQUI, '.datos')
const PG = 54329
const REST = 54330
export const API = 'http://127.0.0.1:54321'
const SECRETO = 'solo-para-pruebas-en-esta-computadora-0123456789'
const LLAVE = new TextEncoder().encode(SECRETO)
const url = (usuario, base = 'postgres') => `postgres://${usuario}:local@127.0.0.1:${PG}/${base}`

const PAQUETE = { win32: 'windows-x86-64.zip', linux: 'linux-static-x86-64.tar.xz' }[process.platform]
const HUELLA = { win32: '3ad205eb1ab18de85b4acd60e0bf4420792579220a75f47d6ce9e0d95936bf56' }[process.platform]

/** Las bibliotecas que faltan en un Windows recién instalado: las trae PostgreSQL y, el resto, Java. */
function prepararWindows() {
  if (process.platform !== 'win32') return
  const bin = path.join(AQUI, 'node_modules/@embedded-postgres/windows-x64/native/bin')
  process.env.PATH = [bin, process.env.JAVA_HOME && path.join(process.env.JAVA_HOME, 'bin'), process.env.PATH].filter(Boolean).join(';')
  if (spawnSync(path.join(bin, 'postgres.exe'), ['--version']).status !== 0)
    salir('A Windows le falta el runtime de Visual C++. Instálalo una vez con:\n  winget install Microsoft.VCRedist.2015+.x64')
}

async function postgrest() {
  if (!PAQUETE) salir('El entorno local funciona en Windows y Linux de 64 bits.')
  const carpeta = path.join(DATOS, 'postgrest-14.0')
  const programa = path.join(carpeta, process.platform === 'win32' ? 'postgrest.exe' : 'postgrest')
  if (existsSync(programa)) return programa
  console.log('  Descargando PostgREST (solo la primera vez)…')
  const r = await fetch(`https://github.com/PostgREST/postgrest/releases/download/v14.0/postgrest-v14.0-${PAQUETE}`)
  if (!r.ok) salir(`No se pudo descargar PostgREST (${r.status}).`)
  const datos = Buffer.from(await r.arrayBuffer())
  if (HUELLA && createHash('sha256').update(datos).digest('hex') !== HUELLA) salir('La descarga de PostgREST no coincide con la publicada.')
  mkdirSync(carpeta, { recursive: true })
  writeFileSync(path.join(carpeta, 'paquete'), datos)
  const tar = process.platform === 'win32' ? 'C:/Windows/System32/tar.exe' : 'tar'
  if (spawnSync(tar, ['-xf', 'paquete'], { cwd: carpeta }).status !== 0) salir('No se pudo descomprimir PostgREST.')
  return programa
}

/** Lo que Supabase trae de fábrica y las migraciones dan por hecho. */
const FABRICA = `
create schema if not exists auth; grant usage on schema auth to public;
create table auth.users (id uuid primary key default gen_random_uuid(), email text unique, clave text);
grant select, insert, references on auth.users to dueno;
create function auth.uid() returns uuid language sql stable as $$select (nullif(current_setting('request.jwt.claims', true), '')::jsonb->>'sub')::uuid$$;
create function auth.role() returns text language sql stable as $$select nullif(current_setting('request.jwt.claims', true), '')::jsonb->>'role'$$;
create publication supabase_realtime; alter publication supabase_realtime owner to dueno;
alter schema public owner to dueno; grant usage on schema public to anon, authenticated, service_role;`

export async function arrancar({ silencio = false } = {}) {
  prepararWindows()
  const programa = await postgrest()
  const carpetaPg = path.join(DATOS, 'pg')
  rmSync(carpetaPg, { recursive: true, force: true })
  const ep = new EmbeddedPostgres({ databaseDir: carpetaPg, user: 'postgres', password: 'local', port: PG, persistent: false, initdbFlags: ['--encoding=UTF8', '--locale=C'], onLog() {}, onError() {} })
  await ep.initialise()
  await ep.start()
  const admin = new pg.Pool({ connectionString: url('postgres') })
  // Sin permisos automáticos en tablas nuevas, como pide docs/despliegue.md: las migraciones otorgan los justos
  await admin.query(`create role anon nologin; create role authenticated nologin; create role service_role nologin bypassrls;
    create role authenticator login password 'local' noinherit; grant anon, authenticated, service_role to authenticator;
    create role dueno login password 'local' createrole bypassrls; grant all on database postgres to dueno;
    grant set on parameter session_replication_role to dueno; ${FABRICA}`)
  const dueno = new pg.Client({ connectionString: url('dueno') })
  await dueno.connect()
  await migrar(dueno)

  const conf = path.join(DATOS, 'postgrest.conf')
  writeFileSync(conf, `db-uri="${url('authenticator')}"\ndb-schemas="public"\ndb-anon-role="anon"\njwt-secret="${SECRETO}"\nserver-host="127.0.0.1"\nserver-port=${REST}\ndb-max-rows=1000\n`)
  const registro = openSync(path.join(DATOS, 'postgrest.log'), 'w')
  const rest = spawn(programa, [conf], { stdio: ['ignore', registro, registro] })

  const estado = { caida: false }
  const pedidos = []
  const puerta = http.createServer((q, r) => void atender(q, r, { admin, estado, pedidos }))
  await new Promise((ok, no) => puerta.once('error', no).listen(54321, '127.0.0.1', ok))
  for (let i = 0; ; i++) {
    if ((await fetch(`http://127.0.0.1:${REST}/`).catch(() => null))?.ok) break
    if (i > 60) salir(`PostgREST no arrancó. Mira ${path.join(DATOS, 'postgrest.log')}`)
    await new Promise((ok) => setTimeout(ok, 250))
  }
  if (!silencio) console.log(`  API local en ${API}`)

  return {
    dbUrl: url('dueno'),
    estado,
    pedidos,
    sql: async (texto, valores) => (await admin.query(texto, valores)).rows,
    /** Otra base vacía con lo de fábrica, para probar que un respaldo se puede restaurar. */
    async baseNueva(nombre) {
      await admin.query(`create database ${nombre} owner dueno`)
      const p = new pg.Client({ connectionString: url('postgres', nombre) })
      await p.connect()
      await p.query(FABRICA)
      await p.end()
      return url('dueno', nombre)
    },
    async parar() {
      puerta.close()
      puerta.closeAllConnections()
      rest.kill()
      await dueno.end().catch(() => {})
      admin.on('error', () => {})
      await admin.end().catch(() => {})
      await ep.stop().catch(() => {})
    },
  }
}

// ---------- Puerta de entrada: /auth/v1 simulado y /rest/v1 hacia PostgREST ----------

const renovables = new Map()
const usuario = (u) => ({
  id: u.id, aud: 'authenticated', role: 'authenticated', email: u.email, email_confirmed_at: new Date().toISOString(), app_metadata: { provider: 'email' }, user_metadata: {},
  identities: [{ id: u.id, identity_id: u.id, user_id: u.id, provider: 'email', identity_data: { email: u.email, sub: u.id } }], created_at: new Date().toISOString(), updated_at: new Date().toISOString(),
})
async function sesion(u) {
  const vence = Math.floor(Date.now() / 1000) + 3600
  const refresco = randomUUID()
  renovables.set(refresco, u)
  const token = await new SignJWT({ email: u.email, role: 'authenticated', session_id: randomUUID() }).setProtectedHeader({ alg: 'HS256' }).setSubject(u.id).setAudience('authenticated').setIssuedAt().setExpirationTime(vence).sign(LLAVE)
  return { access_token: token, token_type: 'bearer', expires_in: 3600, expires_at: vence, refresh_token: refresco, user: usuario(u) }
}

async function atender(q, r, { admin, estado, pedidos }) {
  const trozos = []
  for await (const t of q) trozos.push(t)
  const cuerpo = Buffer.concat(trozos)
  const u = new URL(q.url, API)
  const cors = { 'access-control-allow-origin': '*', 'access-control-allow-headers': q.headers['access-control-request-headers'] ?? '*', 'access-control-allow-methods': '*', 'access-control-expose-headers': '*' }
  const json = (codigo, dato) => {
    pedidos.push(`${q.method} ${u.pathname} ${codigo}`)
    r.writeHead(codigo, { ...cors, 'content-type': 'application/json' }).end(dato == null ? '' : JSON.stringify(dato))
  }
  const uno = async (sql, valores) => (await admin.query(sql, valores)).rows[0]
  try {
    if (q.method === 'OPTIONS') return void r.writeHead(204, cors).end()
    if (estado.caida) return json(503, { message: 'Servidor caído (prueba)' })
    if (u.pathname.startsWith('/auth/v1/')) {
      const accion = u.pathname.slice(9)
      const d = cuerpo.length ? JSON.parse(cuerpo) : {}
      if (accion === 'health') return json(200, { name: 'local' })
      if (accion === 'signup') {
        if (await uno('select 1 from auth.users where email = lower($1)', [d.email])) return json(422, { code: 422, error_code: 'user_already_exists', msg: 'User already registered' })
        return json(200, await sesion(await uno('insert into auth.users (email, clave) values (lower($1), $2) returning *', [d.email, d.password])))
      }
      if (accion === 'token') {
        const x = u.searchParams.get('grant_type') === 'refresh_token' ? renovables.get(d.refresh_token) : await uno('select * from auth.users where email = lower($1) and clave = $2', [d.email, d.password])
        return x ? json(200, await sesion(x)) : json(400, { code: 400, error_code: 'invalid_credentials', msg: 'Invalid login credentials' })
      }
      if (accion === 'logout') return json(204)
      if (accion === 'user') {
        const p = await jwtVerify((q.headers.authorization ?? '').slice(7), LLAVE).catch(() => null)
        if (!p) return json(403, { code: 403, error_code: 'bad_jwt', msg: 'invalid JWT' })
        if (q.method === 'PUT') await admin.query('update auth.users set clave = $1 where id = $2', [d.password, p.payload.sub])
        return json(200, usuario(await uno('select * from auth.users where id = $1', [p.payload.sub])))
      }
      return json(404, { msg: `No simulado: ${accion}` })
    }
    if (u.pathname.startsWith('/rest/v1/')) {
      const { host: _h, connection: _c, 'content-length': _l, ...cab } = q.headers
      // La clave pública no es un JWT: sin sesión se entra como anon
      if (!/^Bearer ey/.test(cab.authorization ?? '')) delete cab.authorization
      const x = await fetch(`http://127.0.0.1:${REST}/${u.pathname.slice(9)}${u.search}`, { method: q.method, headers: cab, body: ['GET', 'HEAD'].includes(q.method) ? undefined : cuerpo })
      const texto = Buffer.from(await x.arrayBuffer())
      pedidos.push(`${q.method} ${u.pathname} ${x.status}${x.status >= 400 ? ` ${texto}` : ''}`)
      const salida = { ...cors }
      for (const k of ['content-type', 'content-range', 'preference-applied', 'location']) if (x.headers.get(k)) salida[k] = x.headers.get(k)
      return void r.writeHead(x.status, salida).end(texto)
    }
    json(404, { message: 'No simulado' })
  } catch (e) {
    json(500, { message: e.message })
  }
}

// ---------- Web compilada, con las cabeceras reales y el worker del calendario ----------

const TIPOS = { '.html': 'text/html', '.css': 'text/css', '.svg': 'image/svg+xml', '.js': 'text/javascript', '.wasm': 'application/wasm', '.ttf': 'font/ttf', '.png': 'image/png', '.webp': 'image/webp', '.woff2': 'font/woff2', '.webmanifest': 'application/manifest+json' }

export async function servirWeb(carpeta, puerto, worker) {
  // La misma política de seguridad que se publica; solo se añade la dirección local
  const csp = readFileSync(path.join(carpeta, '_headers'), 'utf8').match(/Content-Security-Policy: (.*)/)[1].trim().replace('connect-src ', `connect-src ${API} ws://127.0.0.1:54321 `)
  const servidor = http.createServer(async (q, r) => {
    const u = new URL(q.url, `http://127.0.0.1:${puerto}`)
    if (worker && u.pathname.startsWith('/calendario/')) {
      const x = await worker.fetch(new Request(u, { method: q.method }), { SUPABASE_URL: API, SUPABASE_ANON_KEY: 'local', ASSETS: { fetch: async () => new Response('', { status: 404 }) } })
      return void r.writeHead(x.status, Object.fromEntries(x.headers)).end(await x.text())
    }
    let archivo = path.join(carpeta, path.normalize(decodeURIComponent(u.pathname)))
    if (!archivo.startsWith(path.normalize(carpeta)) || !existsSync(archivo) || !path.extname(archivo)) archivo = path.join(carpeta, 'index.html')
    r.writeHead(200, { 'content-type': TIPOS[path.extname(archivo)] ?? 'application/octet-stream', 'content-security-policy': csp }).end(readFileSync(archivo))
  })
  await new Promise((ok, no) => servidor.once('error', no).listen(puerto, '127.0.0.1', ok))
  return { url: `http://127.0.0.1:${puerto}`, parar: () => (servidor.close(), servidor.closeAllConnections()) }
}

export async function compilar(kmp = false) {
  const vite = await import('vite')
  process.env.EXPEDITA_SUPABASE_URL = API
  process.env.EXPEDITA_SUPABASE_ANON_KEY = 'local'
  const web = path.join(DATOS, 'web')
  const raiz = path.resolve(AQUI, '../..')
  await vite.build({ root: raiz, configFile: path.join(raiz, 'vite.config.ts'), logLevel: 'error', build: { outDir: web, emptyOutDir: true } })
  await vite.build({ root: raiz, configFile: false, logLevel: 'error', build: { ssr: path.join(raiz, 'worker/index.ts'), outDir: path.join(DATOS, 'worker'), emptyOutDir: true, rollupOptions: { output: { entryFileNames: 'index.mjs' } } } })
  const worker = (await import(`file://${path.join(DATOS, 'worker/index.mjs').replaceAll('\\', '/')}`)).default
  if (kmp) {
    const r = spawnSync(process.platform === 'win32' ? 'gradlew.bat :composeApp:prepararDespliegueWeb' : './gradlew :composeApp:prepararDespliegueWeb', { cwd: path.join(raiz, 'kmp'), shell: true, stdio: 'inherit' })
    if (r.status !== 0) salir('No compiló la versión Kotlin (necesita Java 21 en JAVA_HOME).')
  }
  return { web, worker, webKmp: path.join(raiz, 'kmp/composeApp/build/despliegue-web') }
}
