import { useEffect, useMemo, useRef, useState } from 'react'
import { CalendarClock } from 'lucide-react'
import {
  clearFilters,
  DEFAULT_MY_BOOKINGS_FILTER,
  toSearchQuery,
  withFilter,
  hasActiveFilters,
  type MyBookingsFilter,
} from '@/domain/booking/myBookingsFilter'
import { useAdminPlaces } from '../../hooks/useAdminPlaces'
import { useBookingsSearch } from '../../hooks/useBookingsSearch'
import { useDebouncedValue } from '../../hooks/useDebouncedValue'
import BookingsFilters from '@/adapters/in/ui/components/BookingsFilters'
import Pagination from '@/adapters/in/ui/components/Pagination'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import { Badge, EmptyState, Loading, Muted } from '@/adapters/in/ui/kit'

const format = new Intl.DateTimeFormat('es-ES', { dateStyle: 'medium', timeStyle: 'short' })
const formatTime = new Intl.DateTimeFormat('es-ES', { timeStyle: 'short' })
const DEFAULT_ZONE = 'Europe/Madrid'

export default function AdminBookings() {
  const { locations, spaces } = useAdminPlaces()
  const [filter, setFilter] = useState<MyBookingsFilter>(DEFAULT_MY_BOOKINGS_FILTER)
  const [text, setText] = useState('')
  const debouncedText = useDebouncedValue(text, 300)
  const resultsRef = useRef<HTMLDivElement>(null)

  // Las fechas del filtro se interpretan en la zona horaria del lugar de la sala elegida (o del primer lugar).
  const timeZone = useMemo(() => {
    const space = spaces.find((s) => s.id === filter.spaceId)
    const location = locations?.find((l) => l.id === (space?.locationId ?? locations[0]?.id))
    return location?.timezone ?? DEFAULT_ZONE
  }, [locations, spaces, filter.spaceId])

  const groups = useMemo(
    () =>
      (locations ?? [])
        .map((l) => ({
          locationName: l.name,
          spaces: spaces.filter((s) => s.locationId === l.id).map((s) => ({ id: s.id, name: s.name })),
        }))
        .filter((g) => g.spaces.length > 0),
    [locations, spaces],
  )

  useEffect(() => {
    setFilter((f) => (f.text === debouncedText.trim() ? f : withFilter(f, { text: debouncedText.trim() })))
  }, [debouncedText])

  const { result, error, loading } = useBookingsSearch(toSearchQuery(filter, timeZone))

  return (
    <section aria-label="Reservas" className="grid gap-4">
      <Muted>Reservas confirmadas que aún no han terminado.</Muted>
      <BookingsFilters
        filter={filter}
        text={text}
        groups={groups}
        onChange={(change) => setFilter((f) => withFilter(f, change))}
        onText={setText}
        onClear={() => {
          setText('')
          setFilter((f) => clearFilters(f))
        }}
      />
      <ErrorMessage error={error} />
      <div ref={resultsRef} tabIndex={-1} aria-busy={loading} className="grid gap-4 outline-none">
        {result === null && !error && <Loading />}
        {result?.total === 0 && (
          <EmptyState
            title={hasActiveFilters({ ...filter, text }) ? 'Ninguna reserva cumple los filtros.' : 'No hay reservas próximas.'}
            icon={<CalendarClock className="size-6" aria-hidden="true" />}
          />
        )}
        <ul className="grid gap-3">
          {result?.items.map((b) => (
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
        {result && result.total > 0 && (
          <Pagination
            page={result.page}
            size={result.size}
            total={result.total}
            count={result.items.length}
            onPage={(page) => {
              setFilter((f) => ({ ...f, page }))
              resultsRef.current?.focus()
            }}
            onSize={(size) => setFilter((f) => ({ ...f, size, page: 0 }))}
          />
        )}
      </div>
    </section>
  )
}
