import { extraerNumeroExpediente } from '../expediente/numero-expediente'
import { esFechaISO, type FechaISO } from '../shared/fecha'

/** Una actuación del «Seguimiento del Expediente» del CEJ. */
export interface MovimientoLeido {
  /** Identifica la actuación dentro del expediente, para no avisar dos veces de lo mismo */
  huella: string
  /** `ingreso` = escrito de parte; `resolucion` = acto del juzgado */
  tipo: 'resolucion' | 'ingreso'
  fecha: FechaISO
  acto?: string
  resolucion?: string
  sumilla?: string
}

export interface FichaCej {
  numero?: string
  organo?: string
  especialista?: string
  estadoProceso?: string
  /** Del más reciente al más antiguo */
  movimientos: MovimientoLeido[]
  /** El seguimiento tiene más páginas: al copiar solo viene la visible */
  masPaginas: boolean
}

/** Etiquetas de la ficha. Todas cortan el valor anterior, aunque no se usen. */
const ETIQUETAS = {
  fechaResolucion: 'Fecha de Resoluci[oó]n',
  fechaIngreso: 'Fecha de Ingreso',
  resolucion: 'Resoluci[oó]n',
  acto: 'Acto',
  sumilla: 'Sumilla',
  expediente: 'Expediente N[°º.]*',
  organo: '[OÓ]rgano Jurisdiccional',
  especialista: 'Especialista Legal',
  estado: 'Estado',
  cabecera:
    'Distrito Judicial|Juez|Fecha de Inicio|Proceso|Observaci[oó]n|Especialidad|Materia(?:\\(s\\)|s)?|Etapa Procesal|Fecha Conclusi[oó]n|Ubicaci[oó]n|Motivo Conclusi[oó]n',
  corte: 'Tipo de Notificaci[oó]n|Fojas|Folios|Prove[ií]do|Descripci[oó]n de Usuario|Destinatario|Anexo(?:\\(s\\)|s)?|Fecha de Env[ií]o|Forma de entrega',
} as const
type Clave = keyof typeof ETIQUETAS

const CLAVES = Object.keys(ETIQUETAS) as Clave[]
const SOLO_CABECERA: ReadonlySet<Clave> = new Set(['expediente', 'organo', 'especialista', 'estado', 'cabecera'])
const esFecha = (k?: Clave) => k === 'fechaResolucion' || k === 'fechaIngreso'
// El espacio previo decide si es etiqueta: ver `esEtiqueta`
const RE_ETIQUETA = new RegExp(`(?<previo>^|[\\n\\t ]+)(?:${CLAVES.map((k) => `(?<${k}>${ETIQUETAS[k]})`).join('|')})[ ]*:`, 'gi')

/** Cada actuación empieza con su número en una línea propia; en el reporte impreso va tras la fecha */
const RE_NUMERO_ACTUACION = /\n[ \t]*\d{1,4}[ \t\n]*$/
const RE_NUMERO_TRAS_FECHA = /^[ \t]*[\d/]+(?: \d{1,2}:\d{2})?[ \t]+\d{1,4}[ \t]*(?:\n|$)/

/**
 * Una etiqueta abre línea o celda. Al copiar un PDF las columnas quedan a un solo espacio: también vale,
 * salvo dentro de una sumilla, donde «Acto:» o «Folios:» son parte del texto.
 */
function esEtiqueta(previo: string, clave: Clave, enSeguimiento: boolean, anterior?: Clave): boolean {
  return previo !== ' ' || (enSeguimiento ? anterior !== 'sumilla' : SOLO_CABECERA.has(clave))
}

/** Unifica la página web y el reporte impreso, que usa columnas separadas con espacios y parte «Órgano / Jurisdiccional:». */
function unificar(texto: string): string {
  return texto
    .replace(/\r\n?|\f/g, '\n')
    .replace(/\u00a0/g, ' ')
    .replace(/[\ue000-\uf8ff]/g, '') // iconos
    .replace(/ {3,}/g, '  ')
    .replace(/(^|\n) *([OÓ]rgano)\s+(?!Jurisdiccional)([^\n]+)\n *Jurisdiccional *:/i, '$1$2 Jurisdiccional: $3\n')
}

function limpiarValor(v: string, sigueOtraActuacion: boolean): string | undefined {
  // Tras el valor pueden venir las cédulas («NOTIFICACION 2026-0001-JP-LA») o los botones
  const lineas = v
    .split(/\n[ \t]*(?:NOTIFICACI[OÓ]N[ ]+\d{4}-\d+|NOTIFICACIONES[ \t]*(?:\n|$)|SEGUIMIENTO DEL EXPEDIENTE|PARTES PROCESALES|Descargar\b|Principal[ \t]+\d|Ver m[aá]s\b)/i)[0]
    .split('\n')
    .map((l) => l.trim())
    .filter(Boolean)
  if (sigueOtraActuacion && /^\d{1,4}$/.test(lineas[lineas.length - 1] ?? '')) lineas.pop()
  const t = lineas.join(' ').replace(/\s+/g, ' ').trim()
  return t && !/^-+$/.test(t) ? t : undefined
}

function fechaPeruana(v?: string): FechaISO | undefined {
  const m = v?.match(/\b(\d{1,2})\/(\d{1,2})\/(\d{4})\b/)
  if (!m) return undefined
  const iso = `${m[3]}-${m[2].padStart(2, '0')}-${m[1].padStart(2, '0')}`
  return esFechaISO(iso) ? iso : undefined
}

/** Resumen corto y estable de un texto (cyrb53). No es criptográfico: solo distingue actuaciones de un expediente. */
function resumir(s: string): string {
  let h1 = 0xdeadbeef
  let h2 = 0x41c6ce57
  for (let i = 0; i < s.length; i++) {
    const c = s.charCodeAt(i)
    h1 = Math.imul(h1 ^ c, 2654435761)
    h2 = Math.imul(h2 ^ c, 1597334677)
  }
  h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909)
  h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909)
  return (4294967296 * (2097151 & h2) + (h1 >>> 0)).toString(36)
}

const normal = (s = '') =>
  s
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim()

/**
 * Lee el texto de la ficha de un expediente copiado del CEJ (Ctrl+A, Ctrl+C en la página de detalle).
 * No consulta el CEJ: la persona hace la búsqueda, su validación y el captcha.
 */
export function leerFichaCej(texto: string): FichaCej {
  const t = unificar(texto)
  const marcas: { clave: Clave; inicio: number; fin: number }[] = []
  let enSeguimiento = false
  for (const m of t.matchAll(RE_ETIQUETA)) {
    const clave = CLAVES.find((k) => m.groups?.[k] !== undefined)!
    if (!esEtiqueta(m.groups!.previo, clave, enSeguimiento, marcas.at(-1)?.clave)) continue
    enSeguimiento ||= esFecha(clave)
    // En el seguimiento, «PROCESO:» o «ESTADO:» al inicio de una línea son parte de la sumilla
    if (!enSeguimiento || !SOLO_CABECERA.has(clave)) marcas.push({ clave, inicio: m.index, fin: m.index + m[0].length })
  }

  const cabecera: Partial<Record<Clave, string>> = {}
  const bloques: { b: Partial<Record<Clave, string>>; numerada: boolean }[] = []
  marcas.forEach(({ clave, inicio, fin }, i) => {
    if (esFecha(clave)) {
      const numerada = RE_NUMERO_ACTUACION.test(t.slice(Math.max(0, inicio - 40), inicio)) || RE_NUMERO_TRAS_FECHA.test(t.slice(fin, fin + 40))
      bloques.push({ b: {}, numerada })
    }
    const siguiente = marcas.at(i + 1)
    const valor = limpiarValor(t.slice(fin, siguiente?.inicio), esFecha(siguiente?.clave))
    const destino = bloques.at(-1)?.b ?? cabecera
    if (valor) destino[clave] ??= valor
  })

  const repetidas = new Map<string, number>()
  const movimientos: MovimientoLeido[] = []
  for (const { b, numerada } of bloques) {
    const fecha = fechaPeruana(b.fechaResolucion ?? b.fechaIngreso)
    // El detalle de cada cédula repite «Fecha de Resolución», pero sin número, acto ni sumilla: no es otra actuación
    if (!fecha || (!b.acto && !b.sumilla && !(numerada && b.resolucion))) continue
    const tipo = b.fechaResolucion ? 'resolucion' : 'ingreso'
    // El CEJ completa la resolución de un escrito cuando lo proveen: no lo convierte en otro
    const base = [tipo, fecha, normal(b.acto), tipo === 'resolucion' ? normal(b.resolucion) : '', normal(b.sumilla)].join('|')
    const n = (repetidas.get(base) ?? 0) + 1
    repetidas.set(base, n)
    movimientos.push({ huella: resumir(n > 1 ? `${base}#${n}` : base), tipo, fecha, acto: b.acto, resolucion: b.resolucion, sumilla: b.sumilla })
  }
  movimientos.sort((a, b) => b.fecha.localeCompare(a.fecha))

  return {
    numero: extraerNumeroExpediente(cabecera.expediente ?? t)?.numero.valor,
    organo: cabecera.organo,
    especialista: cabecera.especialista,
    estadoProceso: cabecera.estado,
    movimientos,
    masPaginas: /(?:^|\s)(?:>>|»)(?:\s|$)/.test(t),
  }
}

/** Título breve de una actuación, p. ej. «AUTO · Res. SIETE». */
export function tituloMovimiento(m: Pick<MovimientoLeido, 'tipo' | 'acto' | 'resolucion'>): string {
  const acto = m.acto ?? (m.tipo === 'ingreso' ? 'Escrito ingresado' : 'Resolución')
  return m.resolucion ? `${acto} · Res. ${m.resolucion}` : acto
}
