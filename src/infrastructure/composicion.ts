import type { Contenedor } from '@/application/contenedor'
import type { LectorExcel } from '@/application/ports'
import { hoyEnLima } from '@/domain/shared/fecha'
import { driveAppsScript, gmailAppsScript } from './google/apps-script'
import { generadorWord } from './word/generador'
import { AsistenteClaude } from './ia/asistente-claude'
import { conCambiosLocales } from './cambios-locales'
import { AuthSupabase } from './supabase/auth'
import { supabaseConfigurado } from './supabase/cliente'
import {
  AccionesSupabase,
  CambiosSupabase,
  AuditoriaSupabase,
  ConfigSupabase,
  EquipoSupabase,
  EnlacesClienteSupabase,
  ExpedientesSupabase,
  JuzgadosSupabase,
  MovimientosCejSupabase,
  VisitasSupabase,
  audienciasSupabase,
  notificacionesSupabase,
  modelosSupabase,
} from './supabase/repositorios'

export const modoDemo = !supabaseConfigurado

/** Raíz de composición: el único lugar que conoce los adaptadores concretos. */
export async function crearContenedor(): Promise<Contenedor> {
  // El lector de Excel solo se usa al importar: se descarga en ese momento
  const excel: LectorExcel = {
    leerHoja: async (archivo, hoja) => (await import('./excel/leer-cuadro')).leerHojaCuadro(archivo, hoja),
    hojas: async (archivo) => (await import('./excel/leer-cuadro')).hojasDelLibro(archivo),
  }
  if (modoDemo) {
    const [{ contenedorMemoria }, { sembrarDemo }, { driveDemo }, { gmailDemo }] = await Promise.all([
      import('./memoria/repositorios'),
      import('./memoria/semilla-demo'),
      import('./memoria/drive-demo'),
      import('./memoria/gmail-demo'),
    ])
    // Si cambia la semilla de demostración, se descarta la copia guardada en el navegador.
    const VERSION_SEMILLA = '4'
    try {
      if (localStorage.getItem('expedita-demo:version') !== VERSION_SEMILLA) {
        Object.keys(localStorage)
          .filter((k) => k.startsWith('expedita-demo:'))
          .forEach((k) => localStorage.removeItem(k))
        localStorage.setItem('expedita-demo:version', VERSION_SEMILLA)
      }
    } catch {
      /* sin almacenamiento: la demo vive solo en memoria */
    }
    const c = { ...contenedorMemoria({ persistir: true }), excel, drive: driveDemo, gmail: gmailDemo }
    await sembrarDemo(c)
    return c
  }
  const auth = new AuthSupabase()
  const org = auth.orgId
  return conCambiosLocales({
    auth,
    expedientes: new ExpedientesSupabase(org),
    acciones: new AccionesSupabase(org),
    notificaciones: notificacionesSupabase(org),
    audiencias: audienciasSupabase(org),
    movimientosCej: new MovimientosCejSupabase(org),
    visitas: new VisitasSupabase(org),
    juzgados: new JuzgadosSupabase(org),
    config: new ConfigSupabase(org),
    equipo: new EquipoSupabase(org),
    enlaces: new EnlacesClienteSupabase(org),
    modelos: modelosSupabase(org),
    word: generadorWord,
    auditoria: new AuditoriaSupabase(org),
    cambios: new CambiosSupabase(org),
    ia: new AsistenteClaude(),
    excel,
    drive: driveAppsScript,
    gmail: gmailAppsScript,
    reloj: { hoy: () => hoyEnLima() },
  })
}
