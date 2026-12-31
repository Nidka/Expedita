// Respaldo cifrado de los datos (esquema público y cuentas de acceso) en respaldos/, que Git ignora.
//   npm run respaldar
//   npm run respaldar -- --abrir <archivo.sql.gz.enc>     lo descifra y descomprime junto al original
// Para restaurar en un proyecto nuevo: `npm run migrar` y luego ejecutar el .sql abierto.
import { createCipheriv, createDecipheriv, pbkdf2Sync, randomBytes } from 'node:crypto'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { gunzipSync, gzipSync } from 'node:zlib'
import { bien, conectar, enRaiz, salir, secreto, titulo } from './comun.mjs'

// Mismo formato que el respaldo nocturno: se abre también con
// openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000
const derivar = (clave, sal) => {
  const k = pbkdf2Sync(clave, sal, 200_000, 48, 'sha256')
  return [k.subarray(0, 32), k.subarray(32)]
}
export function cifrar(datos, clave) {
  const sal = randomBytes(8)
  const c = createCipheriv('aes-256-cbc', ...derivar(clave, sal))
  return Buffer.concat([Buffer.from('Salted__'), sal, c.update(datos), c.final()])
}
export function descifrar(datos, clave) {
  const d = createDecipheriv('aes-256-cbc', ...derivar(clave, datos.subarray(8, 16)))
  return Buffer.concat([d.update(datos.subarray(16)), d.final()])
}

const id = (s) => `"${s.replaceAll('"', '""')}"`

/** SQL que vuelve a insertar todas las filas; las que ya existan se dejan como están. */
export async function volcar(db) {
  // Todo de un mismo instante, aunque alguien esté trabajando
  await db.query('begin isolation level repeatable read read only')
  const tablas = (
    await db.query(`select table_schema as esquema, table_name as tabla from information_schema.tables
      where table_type = 'BASE TABLE' and (table_schema = 'public' or (table_schema = 'auth' and table_name in ('users', 'identities')))
      order by table_schema, table_name`)
  ).rows
  const partes = ['begin;', '-- Sin reglas ni auditoría mientras se copia: las filas ya vienen completas', 'set local session_replication_role = replica;']
  const cuenta = {}
  for (const { esquema, tabla } of tablas) {
    const cols = (
      await db.query(
        `select column_name from information_schema.columns
         where table_schema = $1 and table_name = $2 and is_generated = 'NEVER' order by ordinal_position`,
        [esquema, tabla],
      )
    ).rows.map((c) => id(c.column_name))
    const nombre = `${id(esquema)}.${id(tabla)}`
    // Con orden fijo, dos copias de los mismos datos salen iguales
    const filas = (await db.query(`select to_jsonb(t)::text as f from ${nombre} t order by to_jsonb(t)::text collate "C"`)).rows.map((r) => r.f)
    cuenta[`${esquema}.${tabla}`] = filas.length
    for (let i = 0; i < filas.length; i += 500) {
      const lote = `[${filas.slice(i, i + 500).join(',')}]`.replaceAll("'", "''")
      partes.push(
        `insert into ${nombre} (${cols.join(', ')}) overriding system value select ${cols.join(', ')} from jsonb_populate_recordset(null::${nombre}, '${lote}'::jsonb) on conflict do nothing;`,
      )
    }
  }
  // Los contadores siguen después del último número usado
  const seriales = (
    await db.query(`select c.table_name as t, c.column_name as c from information_schema.columns c join information_schema.tables b using (table_schema, table_name)
      where c.table_schema = 'public' and b.table_type = 'BASE TABLE' and (c.is_identity = 'YES' or c.column_default like 'nextval(%')`)
  ).rows
  for (const s of seriales)
    partes.push(`select setval(pg_get_serial_sequence('public.${id(s.t)}', '${s.c}'), greatest((select max(${id(s.c)}) from public.${id(s.t)}), 1));`)
  await db.query('commit')
  return { sql: [...partes, 'commit;', ''].join('\n'), cuenta }
}

export async function respaldar(db) {
  titulo('Respaldo')
  const clave = secreto('RESPALDO_CLAVE')
  if (clave.length < 12) salir('Falta RESPALDO_CLAVE (12 caracteres o más) en .env.servicios. Guárdala también fuera de esta PC.')
  const { sql, cuenta } = await volcar(db)
  mkdirSync(enRaiz('respaldos'), { recursive: true })
  const archivo = enRaiz('respaldos', `expedita-${new Date().toISOString().slice(0, 19).replaceAll(':', '')}.sql.gz.enc`)
  writeFileSync(archivo, cifrar(gzipSync(sql), clave))
  // Un respaldo que no abre no sirve: se comprueba en el momento
  if (gunzipSync(descifrar(readFileSync(archivo), clave)).toString() !== sql) salir('El respaldo no se pudo volver a leer.')
  bien(`${Object.values(cuenta).reduce((a, b) => a + b, 0)} filas en ${archivo}`)
  return archivo
}

if (import.meta.main) {
  const i = process.argv.indexOf('--abrir')
  if (i > 0) {
    const origen = process.argv[i + 1]
    if (!origen?.endsWith('.enc')) salir('Indica el archivo .sql.gz.enc')
    const destino = origen.replace(/\.gz\.enc$/, '')
    try {
      writeFileSync(destino, gunzipSync(descifrar(readFileSync(origen), secreto('RESPALDO_CLAVE'))))
    } catch {
      salir('No se pudo abrir: la clave no corresponde o el archivo está dañado.')
    }
    bien(`Abierto en ${destino}. Contiene datos de clientes: bórralo al terminar.`)
  } else {
    const db = await conectar()
    await respaldar(db)
    await db.end()
  }
}
