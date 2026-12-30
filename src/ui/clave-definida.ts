/** Recuerda en este navegador que la persona ya creó su contraseña. */
export const CLAVE_DEFINIDA = 'expedita.clave-definida'

export function marcarClaveDefinida() {
  try {
    localStorage.setItem(CLAVE_DEFINIDA, '1')
  } catch {
    /* sin almacenamiento */
  }
}
