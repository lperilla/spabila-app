import { ArrowDown, ArrowUp } from 'lucide-react'
import type { ReactNode } from 'react'
import type { MyBooking } from '@/domain/booking/model'
import { formatInZone, zonedParts } from '@/domain/shared/time'
import { Badge } from '@/adapters/in/ui/kit'

function StatusBadges({ booking, now }: { booking: MyBooking; now: Date }) {
  const started = new Date(booking.start).getTime() <= now.getTime()
  const ended = new Date(booking.end).getTime() <= now.getTime()
  return (
    <span className="flex flex-wrap gap-1.5">
      {booking.status === 'CANCELLED' ? (
        <Badge tone="warn">Cancelada</Badge>
      ) : ended ? (
        <Badge>Finalizada</Badge>
      ) : started ? (
        <Badge tone="accent">En curso</Badge>
      ) : (
        <Badge>Próxima</Badge>
      )}
      {booking.recurring && <Badge>Serie</Badge>}
    </span>
  )
}

const cell = 'max-md:block max-md:py-0.5 md:px-3 md:py-3 md:align-middle'
const label = (text: string) => (
  <span aria-hidden="true" className="mr-1 font-semibold text-slate-500 md:hidden">
    {text}:
  </span>
)

/**
 * Tabla de reservas. En pantallas estrechas cada fila se convierte en una tarjeta para no desbordar a 320 px.
 * Solo presentación: las acciones de cada fila las pinta quien la usa (`actions`).
 */
export default function BookingsTable({
  bookings,
  now,
  newestFirst,
  onToggleSort,
  actions,
}: {
  bookings: readonly MyBooking[]
  now: Date
  newestFirst: boolean
  onToggleSort: () => void
  actions: (booking: MyBooking) => ReactNode
}) {
  const SortIcon = newestFirst ? ArrowDown : ArrowUp
  return (
    <table className="w-full text-left text-sm">
      <caption className="sr-only">Mis reservas</caption>
      <thead className="max-md:sr-only md:border-b md:border-slate-200 md:text-slate-500">
        <tr>
          <th scope="col" className="px-3 py-2" aria-sort={newestFirst ? 'descending' : 'ascending'}>
            <button
              type="button"
              onClick={onToggleSort}
              className="inline-flex min-h-11 items-center gap-1 rounded-lg font-semibold hover:text-slate-900 focus-visible:outline-2 focus-visible:outline-brand-600"
              aria-label={`Fecha, ordenado ${newestFirst ? 'de más reciente a más antigua' : 'de más antigua a más reciente'}. Cambiar orden`}
            >
              Fecha
              <SortIcon className="size-4" aria-hidden="true" />
            </button>
          </th>
          <th scope="col" className="px-3 py-2 font-semibold">Sala</th>
          <th scope="col" className="px-3 py-2 font-semibold">Motivo</th>
          <th scope="col" className="px-3 py-2 font-semibold">Estado</th>
          <th scope="col" className="px-3 py-2 font-semibold">Acciones</th>
        </tr>
      </thead>
      <tbody className="md:divide-y md:divide-slate-100">
        {bookings.map((b) => (
          <tr
            key={b.id}
            className="max-md:mb-3 max-md:block max-md:rounded-2xl max-md:border max-md:border-slate-200 max-md:bg-white max-md:p-4 max-md:shadow-sm"
          >
            <td className={`${cell} font-medium text-slate-900`}>
              {label('Fecha')}
              {formatInZone(b.start, b.timezone)} → {zonedParts(new Date(b.end), b.timezone).time}
            </td>
            <td className={cell}>
              {label('Sala')}
              <span className="font-semibold text-slate-900">{b.spaceName}</span>
              <span className="block text-slate-500">{b.locationName}</span>
            </td>
            <td className={`${cell} text-slate-600`}>
              {b.reason ? (
                <>
                  {label('Motivo')}
                  {b.emoji && (
                    <span className="mr-1" aria-hidden="true">
                      {b.emoji}
                    </span>
                  )}
                  {b.reason}
                </>
              ) : b.emoji ? (
                <span aria-hidden="true">{b.emoji}</span>
              ) : (
                <span className="max-md:hidden text-slate-400">—</span>
              )}
            </td>
            <td className={cell}>
              <StatusBadges booking={b} now={now} />
            </td>
            <td className={cell}>{actions(b)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
