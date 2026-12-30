import type { GeneradorWord } from '@/application/ports'

/** El generador (y su compresor zip) se descarga recién al pedir el primer Word. */
export const generadorWord: GeneradorWord = {
  generar: async (texto, membrete, titulo) => {
    const { generarDocx } = await import('./docx')
    return new Blob([generarDocx(texto, membrete, titulo) as BlobPart], { type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document' })
  },
}
