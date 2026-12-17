import { ChevronLeft, ChevronRight } from 'lucide-react'
import { PAGE_SIZES, pageRange, pageWindow } from '@/domain/booking/myBookingsFilter'
import { Button, Field, Select } from '@/adapters/in/ui/kit'

const pageButton =
  'inline-flex size-11 items-center justify-center rounded-xl text-sm font-semibold transition-colors ' +
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600'

/**
 * Paginación: resumen «11–20 de 53», tamaño de página y navegación Anterior · números · Siguiente.
 * En móvil (<640 px) los números se sustituyen por «Página X de Y». Las páginas llegan y salen con índice 0.
 * Solo presentación.
 */
export default function Pagination({
  page,
  size,
  total,
  count,
  onPage,
  onSize,
  sizes = PAGE_SIZES,
}: {
  page: number
  size: number
  total: number
  /** Elementos de la página actual. */
  count: number
  onPage: (page: number) => void
  onSize: (size: number) => void
  /** Tamaños de página que se ofrecen (por defecto los de «Reservas»). */
  sizes?: readonly number[]
}) {
  const range = pageRange({ page, size, total, count })
  return (
    <nav aria-label="Paginación" className="grid gap-3">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <p role="status" aria-live="polite" className="text-sm text-slate-600">
          {total === 0 ? 'Sin resultados' : `${range.first}–${range.last} de ${total}`}
          <span className="text-slate-500"> · página {page + 1} de {range.pages}</span>
        </p>
        <Field label="Por página" className="w-28">
          <Select value={size} onChange={(e) => onSize(Number(e.target.value))}>
            {sizes.map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </Select>
        </Field>
      </div>
      {range.pages > 1 && (
        <div className="grid grid-cols-2 items-center gap-2 sm:flex sm:justify-center">
          <Button
            variant="secondary"
            disabled={!range.hasPrevious}
            onClick={() => onPage(page - 1)}
            aria-label="Página anterior"
            icon={<ChevronLeft className="size-4" aria-hidden="true" />}
          >
            Anterior
          </Button>
          <p className="order-first col-span-2 text-center text-sm font-medium text-slate-700 sm:hidden" aria-hidden="true">
            Página {page + 1} de {range.pages}
          </p>
          <ul className="hidden items-center gap-1 sm:flex">
            {pageWindow(page, range.pages).map((n, i) =>
              n === '…' ? (
                <li key={`gap-${i}`} aria-hidden="true" className="px-1 text-slate-500">
                  …
                </li>
              ) : (
                <li key={n}>
                  <button
                    type="button"
                    onClick={() => onPage(n)}
                    aria-label={`Página ${n + 1}`}
                    aria-current={n === page ? 'page' : undefined}
                    className={`${pageButton} ${
                      n === page ? 'bg-brand-600 text-white' : 'text-slate-700 hover:bg-slate-100 active:bg-slate-200'
                    }`}
                  >
                    {n + 1}
                  </button>
                </li>
              ),
            )}
          </ul>
          <Button variant="secondary" disabled={!range.hasNext} onClick={() => onPage(page + 1)} aria-label="Página siguiente">
            Siguiente
            <ChevronRight className="size-4" aria-hidden="true" />
          </Button>
        </div>
      )}
    </nav>
  )
}
