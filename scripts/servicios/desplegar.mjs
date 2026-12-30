// Publica todo en el orden correcto: npm run desplegar
//   -- --kmp        publica también la versión Kotlin (necesita Java 21)
//   -- --simular    hace todo menos cambiar la base y publicar
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import path from 'node:path'
import { bien, aviso, conectar, correr, enRaiz, salir, secreto, servicios, titulo } from './comun.mjs'
import { estado, supabaseResponde } from './estado.mjs'
import { migrar } from './migrar.mjs'
import { respaldar } from './respaldar.mjs'
import { verificar } from './verificar.mjs'

const simular = process.argv.includes('--simular')
const kmp = process.argv.includes('--kmp')

verificar()

titulo('Servicios')
if (!(await supabaseResponde()) && !simular) salir('Sin base de datos no se publica: nadie podría entrar.')

// Las webs se compilan antes de tocar la base: si no compilan, no ha cambiado nada
titulo('Compilación')
correr('npx vite build')
if (kmp) correr(process.platform === 'win32' ? 'gradlew.bat :shared:jvmTest :composeApp:prepararDespliegueWeb' : './gradlew :shared:jvmTest :composeApp:prepararDespliegueWeb', { cwd: enRaiz('kmp') })

// Primero la base: una web nueva sobre una base vieja falla; al revés, no
if (secreto('SUPABASE_DB_URL')) {
  const db = await conectar()
  if (simular) await migrar(db, { soloVer: true })
  else {
    const vacia = !(await db.query(`select to_regclass('public.organizaciones') is not null as hay`)).rows[0].hay
    if (vacia) aviso('Base nueva: no hay nada que respaldar')
    else await respaldar(db)
    await migrar(db)
  }
  await db.end()
} else if (simular) aviso('Sin SUPABASE_DB_URL: no se revisaron las migraciones')
else salir('Falta SUPABASE_DB_URL en .env.servicios: sin ella no se puede respaldar ni migrar.')

titulo('Asistente de IA')
if (!secreto('ANTHROPIC_API_KEY') || !secreto('SUPABASE_ACCESS_TOKEN')) aviso('Se omite (opcional): faltan ANTHROPIC_API_KEY y SUPABASE_ACCESS_TOKEN')
else if (simular) aviso('Se publicaría')
else {
  const ref = new URL(servicios.supabaseUrl).hostname.split('.')[0]
  // La clave pasa por un archivo temporal: en la línea de órdenes quedaría a la vista
  const carpeta = mkdtempSync(path.join(tmpdir(), 'expedita-'))
  process.on('exit', () => rmSync(carpeta, { recursive: true, force: true }))
  writeFileSync(path.join(carpeta, 'ia.env'), `ANTHROPIC_API_KEY=${secreto('ANTHROPIC_API_KEY')}\n`, { mode: 0o600 })
  correr(`npx --yes supabase secrets set --env-file "${path.join(carpeta, 'ia.env')}" --project-ref ${ref}`)
  correr(`npx --yes supabase functions deploy asistente --project-ref ${ref}`)
}

titulo('Publicación')
const seco = simular ? ' --dry-run' : ''
correr(`npx --yes wrangler deploy${seco}`)
if (kmp) correr(`npx --yes wrangler deploy --config kmp/wrangler.jsonc${seco}`)

if (simular) bien('Simulación completa: no se publicó nada')
else await estado()
