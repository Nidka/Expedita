// Ejecuta el script de Google del estudio con un Gmail de mentira y peticiones HTTP de verdad.
// En Google todo es síncrono: va en un hilo aparte para que el servidor local pueda contestarle.
import { execFileSync } from 'node:child_process'
import { once } from 'node:events'
import vm from 'node:vm'
import { isMainThread, parentPort, Worker, workerData } from 'node:worker_threads'

export function scriptGoogle(codigo) {
  const hilo = new Worker(new URL(import.meta.url), { workerData: codigo })
  const pedir = async (orden) => {
    hilo.postMessage(orden)
    const [r] = await once(hilo, 'message')
    Object.assign(g, r.estado)
    if (r.error) throw new Error(r.error)
  }
  const g = {
    enviados: [],
    disparadores: [],
    /** Llega un correo al buzón. */
    llega: (id, haceMs, asunto, texto) => pedir({ correo: { id, fecha: Date.now() - haceMs, asunto, texto } }),
    correr: (funcion, { dia = '3' } = {}) => pedir({ funcion, dia }),
    cerrar: () => hilo.terminate(),
  }
  return g
}

function preparar(codigo) {
  const g = { buzon: [], enviados: [], disparadores: [], dia: '3' }
  const propiedades = {}
  // UrlFetchApp es síncrono: la petición se hace en otro proceso
  const PEDIR = `const [u,o]=JSON.parse(require('fs').readFileSync(0,'utf8'));fetch(u,o).then(async r=>process.stdout.write(JSON.stringify([r.status,await r.text()])))`
  const disparador = (f) => {
    const t = { getHandlerFunction: () => f }
    const x = { timeBased: () => x, everyMinutes: () => x, everyDays: () => x, atHour: () => x, inTimezone: () => x, create: () => g.disparadores.push(t) }
    return x
  }
  const contexto = vm.createContext({
    Logger: { log() {} },
    Utilities: { formatDate: () => g.dia },
    PropertiesService: { getScriptProperties: () => ({ getProperty: (k) => propiedades[k] ?? null, setProperty: (k, v) => void (propiedades[k] = v) }) },
    LockService: { getScriptLock: () => ({ tryLock: () => true, releaseLock() {} }) },
    ScriptApp: { getProjectTriggers: () => [...g.disparadores], deleteTrigger: (t) => void (g.disparadores = g.disparadores.filter((x) => x !== t)), newTrigger: disparador },
    GmailApp: {
      search(consulta, desde, cuantos) {
        const despues = Number(consulta.match(/after:(\d+)/)[1]) * 1000
        return g.buzon.filter((m) => m.getDate() >= despues).slice(desde, desde + cuantos).map((m) => ({ getMessages: () => [m] }))
      },
      sendEmail: (para, asunto, texto, opciones) => g.enviados.push({ para, asunto, texto, ...opciones }),
    },
    UrlFetchApp: {
      fetch(url, o) {
        const [estado, texto] = JSON.parse(execFileSync(process.execPath, ['-e', PEDIR], { encoding: 'utf8', input: JSON.stringify([url, { method: o.method, headers: { ...o.headers, 'content-type': o.contentType }, body: o.payload }]) }))
        return { getResponseCode: () => estado, getContentText: () => texto }
      },
    },
  })
  vm.runInContext(codigo, contexto)
  parentPort.on('message', ({ correo, funcion, dia }) => {
    let error
    if (correo) {
      g.buzon.push({ getId: () => correo.id, getDate: () => new Date(correo.fecha), getFrom: () => 'aviso@pj.gob.pe', getSubject: () => correo.asunto, getPlainBody: () => correo.texto })
    } else {
      g.dia = dia
      g.enviados = []
      try {
        vm.runInContext(`${funcion}()`, contexto)
      } catch (e) {
        error = e.message
      }
    }
    // «enviados» son los correos de la última función ejecutada
    parentPort.postMessage({ error, estado: { enviados: g.enviados, disparadores: g.disparadores.map((t) => t.getHandlerFunction()).sort() } })
  })
}

if (!isMainThread && workerData) preparar(workerData)
