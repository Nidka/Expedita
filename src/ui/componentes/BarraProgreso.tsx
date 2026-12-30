import { cn } from '@/lib/utils'

/** Barra de progreso de la guía (también se usa en Inicio y en Ayuda). */
export function BarraProgreso({ hechos, total, className }: { hechos: number; total: number; className?: string }) {
  return (
    <div
      role="progressbar"
      aria-label="Primeros pasos completados"
      aria-valuemin={0}
      aria-valuemax={total}
      aria-valuenow={hechos}
      className={cn('h-1.5 overflow-hidden rounded-full bg-muted', className)}
    >
      <div data-movimiento="espacial" className="h-full origin-left animate-[llenar_700ms_var(--ease-apple)_both] rounded-full bg-primary transition-[width] duration-500" style={{ width: `${(hechos / Math.max(total, 1)) * 100}%` }} />
    </div>
  )
}
