// Aplica en orden las migraciones que falten. Usa la misma tabla de historial que la CLI de Supabase.
//   npm run migrar              aplica
//   npm run migrar -- --ver     solo muestra lo que falta
import { readFileSync, readdirSync } from 'node:fs'
import { aviso, bien, conectar, enRaiz, salir, titulo } from './comun.mjs'

const CARPETA = enRaiz('supabase/migrations')

const columna = (tabla, col) => `exists (select 1 from information_schema.columns where table_schema='public' and table_name='${tabla}' and column_name='${col}')`
const tabla = (t) => `to_regclass('public.${t}') is not null`
const funcion = (f) => `exists (select 1 from pg_proc where proname='${f}' and pronamespace='public'::regnamespace)`

/** Las primeras se aplicaron a mano en el SQL Editor, sin historial: así se reconoce que ya están. */
const YA_ESTA = {
  20261105000000: tabla('organizaciones'),
  20261106000000: columna('config_org', 'drive_url'),
  20261107000000: columna('config_org', 'gmail_url'),
  20261108000000: funcion('resumen_diario'),
  20261109000000: tabla('enlaces_cliente'),
  20261110000000: tabla('modelos_escrito'),
  20261111000000: `exists (select 1 from pg_policies where schemaname='public' and policyname='expedientes_eliminar')`,
  20261112000000: columna('config_org', 'token_calendario'),
  20261230000000: tabla('movimientos_cej'),
  20261231000000: funcion('registrar_avisos_sinoe'),
}

export async function migrar(db, { soloVer = false } = {}) {
  titulo('Migraciones')
  const historial = (await db.query(`select to_regclass('supabase_migrations.schema_migrations') is not null as hay`)).rows[0].hay
  const hechas = new Set(historial ? (await db.query('select version from supabase_migrations.schema_migrations')).rows.map((f) => f.version) : [])
  if (!soloVer) {
    await db.query(`create schema if not exists supabase_migrations;
      create table if not exists supabase_migrations.schema_migrations (version text primary key, statements text[], name text)`)
  }
  let faltan = 0
  for (const archivo of readdirSync(CARPETA).filter((f) => f.endsWith('.sql')).sort()) {
    const [, version, nombre] = archivo.match(/^(\d+)_(.+)\.sql$/)
    if (hechas.has(version)) continue
    const anotar = () => db.query('insert into supabase_migrations.schema_migrations (version, name) values ($1, $2)', [version, nombre])
    if (YA_ESTA[version] && (await db.query(`select ${YA_ESTA[version]} as si`)).rows[0].si) {
      if (!soloVer) await anotar()
      aviso(`${nombre}: ya estaba aplicada`)
      continue
    }
    faltan++
    if (soloVer) {
      aviso(`${nombre}: falta`)
      continue
    }
    // Entera o nada: si algo falla, la base queda como estaba
    try {
      await db.query('begin')
      await db.query(readFileSync(`${CARPETA}/${archivo}`, 'utf8'))
      await anotar()
      await db.query('commit')
    } catch (e) {
      await db.query('rollback')
      salir(`${archivo}: ${e.message}. No se cambió nada con esta migración.`)
    }
    bien(`${nombre}: aplicada`)
  }
  if (!faltan) bien('La base está al día')
  // PostgREST vuelve a leer el esquema
  if (!soloVer) await db.query(`notify pgrst, 'reload schema'`)
  return faltan
}

if (import.meta.main) {
  const db = await conectar()
  await migrar(db, { soloVer: process.argv.includes('--ver') })
  await db.end()
}
