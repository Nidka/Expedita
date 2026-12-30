import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Michi } from './componentes/marca'

/** Falló la primera carga: se dice con claridad en vez de mostrar el estudio vacío. */
export function SinDatos({ reintentar }: { reintentar: () => Promise<void> }) {
  const [probando, setProbando] = useState(false)
  const probar = async () => {
    setProbando(true)
    try {
      await reintentar()
    } catch {
      setProbando(false)
    }
  }
  return (
    <main className="grid min-h-dvh place-items-center bg-background px-6 py-16 text-center">
      <div className="medida flex flex-col items-center" role="alert">
        <Michi pose="pensando" className="mb-6 size-28" />
        <h1 className="text-[1.75rem] leading-tight font-semibold tracking-tight">No pudimos cargar tus datos</h1>
        <p className="mt-3 mb-8 text-[0.9375rem] text-muted-foreground">
          Puede ser tu conexión o el servidor. Tus datos no se han borrado. Mientras tanto, revisa tus plazos por otro medio.
        </p>
        <Button onClick={() => void probar()} disabled={probando}>
          {probando ? 'Reintentando…' : 'Reintentar'}
        </Button>
      </div>
    </main>
  )
}
