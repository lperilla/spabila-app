import { ChevronLeft, ChevronRight } from 'lucide-react'
import { PAGE_SIZES, pageRange } from '@/domain/booking/myBookingsFilter'
import { Button, Field, Select } from '@/adapters/in/ui/kit'

/** Resumen «11–20 de 53», página anterior/siguiente y tamaño de página. Solo presentación. */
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
  /** Tamaños de página que se ofrecen (por defecto los de «Mis reservas»). */
  sizes?: readonly number[]
}) {
  const range = pageRange({ page, size, total, count })
  return (
    <nav aria-label="Paginación" className="flex flex-wrap items-end justify-between gap-3">
      <p role="status" className="text-sm text-slate-600">
        {total === 0 ? 'Sin resultados' : `${range.first}–${range.last} de ${total}`}
        <span className="text-slate-400"> · página {page + 1} de {range.pages}</span>
      </p>
      <div className="flex flex-wrap items-end gap-2">
        <Field label="Por página" className="w-28">
          <Select value={size} onChange={(e) => onSize(Number(e.target.value))}>
            {sizes.map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </Select>
        </Field>
        <Button variant="secondary" disabled={!range.hasPrevious} onClick={() => onPage(page - 1)} icon={<ChevronLeft className="size-4" aria-hidden="true" />}>
          Anterior
        </Button>
        <Button variant="secondary" disabled={!range.hasNext} onClick={() => onPage(page + 1)}>
          Siguiente
          <ChevronRight className="size-4" aria-hidden="true" />
        </Button>
      </div>
    </nav>
  )
}
