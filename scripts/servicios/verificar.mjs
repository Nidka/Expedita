// Comprobaciones del código antes de publicar: npm run verificar
import { execFileSync } from 'node:child_process'
import { existsSync, readFileSync, readdirSync } from 'node:fs'
import { bien, correr, enRaiz, RAIZ, salir, servicios, titulo } from './comun.mjs'

export function verificar() {
  titulo('Configuración')
  if (!/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(servicios.supabaseUrl)) salir('servicios.json: supabaseUrl debe ser https://<proyecto>.supabase.co')
  // La clave antigua es un JWT; se mira que no sea la de administrador
  const partes = servicios.supabaseAnonKey.split('.')
  const rol = partes.length === 3 ? JSON.parse(Buffer.from(partes[1], 'base64url')).role : null
  if (servicios.supabaseAnonKey.startsWith('sb_secret_') || rol === 'service_role') salir('servicios.json tiene la clave SECRETA de Supabase. Va la pública (publishable o anon).')
  bien('servicios.json')

  const propios = enRaiz('scripts/google')
  const enKotlin = enRaiz('kmp/composeApp/src/commonMain/composeResources/files')
  for (const f of readdirSync(propios)) {
    const [a, b] = [`${propios}/${f}`, `${enKotlin}/${f}`].map((r) => (existsSync(r) ? readFileSync(r, 'utf8').replaceAll('\r\n', '\n') : null))
    if (a !== b) salir(`${f} es distinto en scripts/google y en la app Kotlin. Copia el de scripts/google.`)
  }
  bien('Scripts de Google iguales en las dos versiones')

  // Lo que Git subiría: ni claves ni archivos con datos de clientes
  const archivos = execFileSync('git', ['ls-files', '-co', '--exclude-standard'], { cwd: RAIZ, encoding: 'utf8', maxBuffer: 1e8 }).split('\n').filter(Boolean)
  const CLAVES = /sk-ant-[\w-]{20,}|sb_secret_[\w-]{10,}|sbp_[a-f0-9]{30,}|ghp_\w{30,}|-----BEGIN [A-Z ]*PRIVATE KEY|postgres(?:ql)?:\/\/[^\s:'"<>]+:[^\s@'"<>[\]$]{6,}@(?!127\.0\.0\.1|localhost)/
  for (const f of archivos) {
    if (!existsSync(enRaiz(f))) continue
    if (/\.(xlsx?|csv|dump|enc)$|(^|\/)\.env(\.(?!example|servicios\.example)|$)/.test(f)) salir(`${f} no debe subirse a GitHub.`)
    if (/\.(png|webp|ttf|jar|ico|jpg)$/.test(f)) continue
    if (CLAVES.test(readFileSync(enRaiz(f), 'utf8'))) salir(`${f} parece contener una clave secreta.`)
  }
  bien(`Sin claves ni datos de clientes en ${archivos.length} archivos`)

  titulo('Código')
  correr('npx tsc -b')
  correr('npx oxlint --quiet')
  correr('npx vitest run')
}

if (import.meta.main) verificar()
