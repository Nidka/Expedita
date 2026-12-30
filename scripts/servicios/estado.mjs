// Estado de todos los servicios, sin cambiar nada y sin necesitar claves: npm run estado
import { aviso, bien, mal, servicios, titulo } from './comun.mjs'

const pedir = (url, opciones = {}) => fetch(url, { ...opciones, signal: AbortSignal.timeout(12_000) }).catch((e) => ({ ok: false, status: 0, causa: e.cause?.code ?? e.name }))
const cab = { apikey: servicios.supabaseAnonKey, 'Content-Type': 'application/json' }
const rpc = (f, cuerpo) => pedir(`${servicios.supabaseUrl}/rest/v1/rpc/${f}`, { method: 'POST', headers: cab, body: JSON.stringify(cuerpo) })

/** ¿Responde la base? Devuelve false si no se puede seguir. */
export async function supabaseResponde() {
  const r = await pedir(`${servicios.supabaseUrl}/auth/v1/health`, { headers: cab })
  if (r.status === 200) return bien('Supabase responde'), true
  if (r.causa === 'ENOTFOUND') mal('Supabase: la dirección no existe. El proyecto está pausado o borrado: supabase.com → expedita → Restore')
  else if (r.status === 401) mal('Supabase responde, pero rechaza la clave pública de servicios.json')
  else mal(`Supabase no responde (${r.causa ?? r.status})`)
  return false
}

export async function estado() {
  titulo('Base de datos')
  const vive = await supabaseResponde()
  if (vive) {
    // Con una clave falsa, una función instalada contesta «No autorizado»; una que falta, 404
    for (const [f, cuerpo, nombre] of [
      ['resumen_diario', { p_token: 'x' }, 'Recordatorio diario'],
      ['calendario_eventos', { p_token: 'x' }, 'Calendario'],
      ['registrar_avisos_sinoe', { p_token: 'x', p_avisos: [] }, 'Avisos del SINOE'],
    ]) {
      const r = await rpc(f, cuerpo)
      if (r.status === 404) mal(`${nombre}: falta en la base → npm run migrar`)
      else bien(`${nombre}: instalado`)
    }
    const cej = await pedir(`${servicios.supabaseUrl}/rest/v1/movimientos_cej?select=id&limit=1`, { headers: cab })
    if (cej.status === 404) mal('Ronda CEJ: falta en la base → npm run migrar')
    else bien('Ronda CEJ: instalada')
    const ia = await pedir(`${servicios.supabaseUrl}/functions/v1/asistente`, { method: 'OPTIONS' })
    if (ia.ok) bien('Asistente de IA: publicado')
    else aviso('Asistente de IA: sin publicar (opcional)')
  }

  titulo('Webs')
  for (const [nombre, url] of [['React', servicios.webReact], ['Kotlin', servicios.webKmp]]) {
    const r = await pedir(url)
    if (r.status === 200) bien(`${nombre}: ${url}`)
    else aviso(`${nombre}: sin publicar (${url})`)
  }

  titulo('GitHub')
  const repo = await pedir(`https://api.github.com/repos/${servicios.repositorio}`)
  if (repo.status === 200) mal('El repositorio es PÚBLICO: Settings → General → Change visibility → Make private')
  else if (repo.status === 404) bien('El repositorio es privado')
  else aviso('No se pudo consultar GitHub')
  if (repo.status === 200) {
    const f = await pedir(`https://api.github.com/repos/${servicios.repositorio}/actions/workflows/respaldo.yml/runs?per_page=1&status=success`)
    const ultimo = f.ok ? (await f.json()).workflow_runs?.[0] : null
    if (ultimo) bien(`Último respaldo nocturno correcto: ${ultimo.created_at}`)
    else mal('Respaldo nocturno: nunca ha terminado bien. Faltan los secretos SUPABASE_DB_URL y RESPALDO_CLAVE en GitHub')
  } else aviso('Respaldo nocturno: revísalo en GitHub → Actions')
  return vive
}

if (import.meta.main) process.exitCode = (await estado()) ? 0 : 1
