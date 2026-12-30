/**
 * Expedita · Correo del estudio (Google Apps Script)
 *
 * Un solo script, autorizado una sola vez, hace dos cosas aunque Expedita y la computadora estén cerradas:
 *   · Avisos del SINOE: cada 5 minutos busca en este Gmail los avisos, los registra en Expedita con su expediente
 *     y escribe al equipo cuando llega uno nuevo.
 *   · Recordatorio diario: de lunes a viernes a las 8:00 (Lima) envía lo vencido, lo que vence en 7 días y las
 *     audiencias de los próximos 3 días. Si no hay nada pendiente, no envía nada.
 * No borra ni modifica correos, y nunca pide la contraseña del SINOE.
 *
 * Instalación (una sola vez, con la cuenta de Gmail que recibe los avisos del SINOE):
 *   1. En Expedita → Ajustes → SINOE pulsa «Copiar script» (ya viene con los datos del estudio).
 *   2. script.google.com → Nuevo proyecto → pega y guarda.
 *   3. Elige la función «activar», pulsa Ejecutar y autoriza. Listo.
 *   Para probar el recordatorio en el momento: «enviarAhora». Para dejar de usar todo: «desactivar».
 */
const SUPABASE_URL = '__SUPABASE_URL__'
const CLAVE_PUBLICA = '__CLAVE_PUBLICA__'
const CLAVE_ESTUDIO = '__CLAVE_ESTUDIO__'
const APP_URL = '__APP_URL__'

/** Pon false en lo que no quieras usar y vuelve a ejecutar «activar». */
const AVISOS_SINOE = true
const RECORDATORIO_DIARIO = true

/** Qué correos se leen; misma sintaxis que el buscador de Gmail. */
const BUSCAR = 'from:pj.gob.pe'
const DIAS_INICIO = 15
const POR_ENVIO = 50
const MAX_TEXTO = 6000

function activar() {
  desactivar()
  if (RECORDATORIO_DIARIO) {
    ScriptApp.newTrigger('recordatorioDiario').timeBased().everyDays(1).atHour(8).inTimezone('America/Lima').create()
    Logger.log('Recordatorio activado: lunes a viernes a las 8:00 (Lima).')
  }
  if (AVISOS_SINOE) {
    // La primera revisión trae los últimos días sin escribir al equipo
    const r = procesar(false)
    ScriptApp.newTrigger('revisarSinoe').timeBased().everyMinutes(5).create()
    Logger.log('SINOE activado: se revisa cada 5 minutos. Avisos registrados ahora: ' + r.nuevas.length + '; correos sin número de expediente: ' + r.sinNumero + '.')
  }
}

function desactivar() {
  ScriptApp.getProjectTriggers().forEach(function (t) {
    const f = t.getHandlerFunction()
    if (f === 'revisarSinoe' || f === 'recordatorioDiario') ScriptApp.deleteTrigger(t)
  })
}

// ---------- Avisos del SINOE ----------

function revisarSinoe() {
  // Si la revisión anterior sigue en curso, esta se omite
  const turno = LockService.getScriptLock()
  if (!turno.tryLock(1000)) return
  try {
    procesar(true)
  } finally {
    turno.releaseLock()
  }
}

function procesar(escribir) {
  const props = PropertiesService.getScriptProperties()
  const inicio = Date.now()
  const marca = Number(props.getProperty('REVISADO_HASTA')) || inicio - DIAS_INICIO * 86400000
  // Una hora de margen por los correos que Gmail entrega tarde; Expedita descarta los repetidos
  const desde = marca - 3600000
  const mensajes = leerCorreos(BUSCAR + ' after:' + Math.floor(desde / 1000), desde)
  const total = { nuevas: [], sinNumero: 0, correos: [] }
  // Aunque no haya correos se avisa a Expedita, para que muestre la hora de la última revisión
  for (let i = 0; i === 0 || i < mensajes.length; i += POR_ENVIO) {
    const r = enviarAExpedita(mensajes.slice(i, i + POR_ENVIO))
    total.nuevas = total.nuevas.concat(r.nuevas)
    total.sinNumero += r.sin_numero
    total.correos = r.correos
  }
  // Solo avanza si todo se guardó: si algo falla, se reintenta en la próxima revisión
  props.setProperty('REVISADO_HASTA', String(inicio))
  if (escribir && total.nuevas.length && total.correos.length) escribirAlEquipo(total)
  return total
}

function leerCorreos(consulta, desde) {
  const mensajes = []
  for (let pagina = 0; ; pagina += 50) {
    const hilos = GmailApp.search(consulta, pagina, 50)
    hilos.forEach(function (hilo) {
      hilo.getMessages().forEach(function (m) {
        if (m.getDate().getTime() >= desde) mensajes.push(datosDe(m))
      })
    })
    if (hilos.length < 50) return mensajes
  }
}

function datosDe(m) {
  return {
    id: m.getId(),
    fecha: m.getDate().toISOString(),
    de: m.getFrom(),
    asunto: m.getSubject(),
    texto: (m.getPlainBody() || '').slice(0, MAX_TEXTO),
  }
}

function enviarAExpedita(avisos) {
  return llamar('registrar_avisos_sinoe', { p_token: CLAVE_ESTUDIO, p_avisos: avisos })
}

function escribirAlEquipo(total) {
  const n = total.nuevas.length
  const lista = total.nuevas.map(function (a) { return a.asunto + ' — ' + a.expediente })
  const html =
    '<div style="font-family:-apple-system,Segoe UI,Roboto,sans-serif;color:#1c1b19;max-width:560px">' +
    '<h2 style="margin:0;font-size:20px">' + (n === 1 ? 'Llegó una notificación' : 'Llegaron ' + n + ' notificaciones') + '</h2><ul>' +
    total.nuevas.map(function (a) {
      return '<li style="margin:8px 0"><b>' + esc(a.asunto) + '</b><br><span style="color:#6b6660">' + esc(a.expediente) + '</span></li>'
    }).join('') +
    '</ul><p>Falta definir el plazo de cada una.</p><p><a href="' + APP_URL + '/bandeja" style="background:#141b2e;color:#fff;padding:10px 16px;border-radius:8px;text-decoration:none">Abrir Expedita</a></p></div>'
  GmailApp.sendEmail(total.correos[0], 'Expedita · ' + (n === 1 ? 'Nueva notificación del SINOE' : n + ' notificaciones nuevas del SINOE'), lista.join('\n') + '\n\n' + APP_URL + '/bandeja', {
    htmlBody: html,
    bcc: total.correos.slice(1).join(','),
    name: 'Expedita',
  })
}

// ---------- Recordatorio diario ----------

function recordatorioDiario() {
  const dia = Number(Utilities.formatDate(new Date(), 'America/Lima', 'u')) // 1 = lunes … 7 = domingo
  if (dia >= 6) return
  enviar(false)
}

function enviarAhora() {
  enviar(true)
}

function enviar(siempre) {
  const d = llamar('resumen_diario', { p_token: CLAVE_ESTUDIO })
  if (!d.correos || !d.correos.length) return
  if (!siempre && !d.plazos.length && !d.audiencias.length) return

  const hoy = d.fecha
  const vencidos = d.plazos.filter(function (p) { return p.vence && p.vence < hoy })
  const porVencer = d.plazos.filter(function (p) { return !p.vence || p.vence >= hoy })
  const fila = function (p) {
    return '<tr><td style="padding:6px 12px 6px 0;color:#6b6660;white-space:nowrap">' + (p.vence || 'sin plazo') + '</td>' +
      '<td style="padding:6px 0"><b>' + esc(p.titulo) + '</b><br><span style="color:#6b6660">' + esc(p.tipo) + ' · ' + esc(p.expediente) + '</span></td></tr>'
  }
  const filaAud = function (a) {
    return '<tr><td style="padding:6px 12px 6px 0;color:#6b6660;white-space:nowrap">' + a.fecha + (a.hora ? ' ' + a.hora : '') + '</td>' +
      '<td style="padding:6px 0"><b>Audiencia de ' + esc(String(a.tipo).toLowerCase()) + '</b><br><span style="color:#6b6660">' + esc(a.expediente) + ' · ' + esc(a.modalidad) + '</span></td></tr>'
  }
  const seccion = function (titulo, filas, color) {
    if (!filas.length) return ''
    return '<h3 style="margin:24px 0 8px;font-size:15px;color:' + color + '">' + titulo + ' · ' + filas.length + '</h3><table style="border-collapse:collapse;font-size:14px">' + filas.join('') + '</table>'
  }
  const html =
    '<div style="font-family:-apple-system,Segoe UI,Roboto,sans-serif;color:#1c1b19;max-width:560px">' +
    '<p style="font-size:13px;color:#6b6660;margin:0">' + esc(d.estudio) + ' · ' + hoy + '</p>' +
    '<h2 style="margin:4px 0 0;font-size:20px">Lo que toca hoy</h2>' +
    seccion('Vencidos', vencidos.map(fila), '#c4291c') +
    seccion('Próximos 7 días', porVencer.map(fila), '#8a4b00') +
    seccion('Audiencias', d.audiencias.map(filaAud), '#264769') +
    (!d.plazos.length && !d.audiencias.length ? '<p>Nada pendiente. Todo al día.</p>' : '') +
    '<p style="margin-top:28px"><a href="' + APP_URL + '" style="background:#8c1d2b;color:#fff;padding:10px 16px;border-radius:8px;text-decoration:none">Abrir Expedita</a></p>' +
    '</div>'
  const asunto = 'Expedita · ' + (vencidos.length ? vencidos.length + ' vencido(s) · ' : '') + porVencer.length + ' por vencer · ' + d.audiencias.length + ' audiencia(s)'
  GmailApp.sendEmail(d.correos[0], asunto, 'Abre Expedita para ver el detalle: ' + APP_URL, {
    htmlBody: html,
    bcc: d.correos.slice(1).join(','),
    name: 'Expedita',
  })
}

// ---------- Común ----------

function llamar(funcion, datos) {
  const r = UrlFetchApp.fetch(SUPABASE_URL + '/rest/v1/rpc/' + funcion, {
    method: 'post',
    contentType: 'application/json',
    headers: { apikey: CLAVE_PUBLICA },
    payload: JSON.stringify(datos),
    muteHttpExceptions: true,
  })
  if (r.getResponseCode() !== 200) throw new Error('Expedita respondió ' + r.getResponseCode() + ': ' + r.getContentText())
  return JSON.parse(r.getContentText())
}

function esc(s) {
  return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
}
