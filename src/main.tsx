import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { toast } from 'sonner'
import { ThemeProvider } from 'next-themes'
import './index.css'
import { Toaster } from '@/components/ui/sonner'
import { TooltipProvider } from '@/components/ui/tooltip'
import { crearContenedor } from '@/infrastructure/composicion'
import { ProveedorContenedor } from '@/ui/contexto'
import { App } from '@/ui/App'
import { ErrorInesperado } from '@/ui/ErrorInesperado'

// Red de seguridad: si guardar algo falla y la pantalla no lo dijo, se dice aquí
window.addEventListener('unhandledrejection', (e) => {
  if (e.reason instanceof Error && e.reason.name !== 'AbortError') toast.error(e.reason.message)
})

const raiz = createRoot(document.getElementById('root')!)

crearContenedor().then((contenedor) =>
  raiz.render(
    <StrictMode>
      <ThemeProvider attribute="class" defaultTheme="system" enableSystem disableTransitionOnChange>
        <TooltipProvider>
          <ProveedorContenedor contenedor={contenedor}>
            <ErrorInesperado>
              <App />
            </ErrorInesperado>
          </ProveedorContenedor>
          <Toaster richColors closeButton position="top-center" />
        </TooltipProvider>
      </ThemeProvider>
    </StrictMode>,
  ),
)
