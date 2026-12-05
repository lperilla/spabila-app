import { CalendarClock } from 'lucide-react'
import { useUpcomingBookings } from '../../hooks/useUpcomingBookings'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import { Badge, EmptyState, Loading, Muted } from '@/adapters/in/ui/kit'

const format = new Intl.DateTimeFormat('es-ES', { dateStyle: 'medium', timeStyle: 'short' })
const formatTime = new Intl.DateTimeFormat('es-ES', { timeStyle: 'short' })

export default function AdminBookings() {
  const { bookings, error } = useUpcomingBookings()

  return (
    <section aria-label="Reservas" className="grid gap-4">
      <Muted>Reservas confirmadas que aún no han terminado.</Muted>
      <ErrorMessage error={error} />
      {bookings === null && !error && <Loading />}
      {bookings?.length === 0 && (
        <EmptyState title="No hay reservas próximas." icon={<CalendarClock className="size-6" aria-hidden="true" />} />
      )}
      <ul className="grid gap-3">
        {bookings?.map((b) => (
          <li
            key={b.id}
            className="flex items-start justify-between gap-3 rounded-2xl border border-slate-200/80 bg-white p-4 shadow-sm shadow-slate-900/5 transition-all duration-200 hover:shadow-md"
          >
            <div className="min-w-0">
              <strong className="block text-slate-900">
                {b.locationName} · {b.spaceName}
              </strong>
              <div className="text-slate-700">
                {format.format(new Date(b.start))} – {formatTime.format(new Date(b.end))}
              </div>
              <div className="text-sm text-slate-500">
                {b.userName} ({b.userEmail}){b.reason ? ` · ${b.reason}` : ''}
              </div>
            </div>
            <Badge>#{b.id}</Badge>
          </li>
        ))}
      </ul>
    </section>
  )
}
