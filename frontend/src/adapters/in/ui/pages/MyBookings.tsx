import { Clock, MapPin } from 'lucide-react'
import { useState } from 'react'
import type { MyBooking } from '@/domain/booking/model'
import { formatInZone, zonedParts } from '@/domain/shared/time'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import { Button, Card, EmptyState, Loading, Page, PageTitle } from '@/adapters/in/ui/kit'
import BookingActions, { type RunAction } from '../components/BookingActions'
import { useCatalog } from '../hooks/useCatalog'
import { useCatalogClosures } from '../hooks/useCatalogClosures'
import { useMyBookings } from '../hooks/useMyBookings'
import BookingForm, { type BookingDraft } from './BookingForm'

export default function MyBookings({ onGoToCalendar }: { onGoToCalendar: () => void }) {
  const { bookings, error: loadError, reload } = useMyBookings()
  const [actionError, setError] = useState<unknown>(null)
  const [ok, setOk] = useState<string | null>(null)
  const { locations } = useCatalog()
  const [editing, setEditing] = useState<{ booking: MyBooking; draft: BookingDraft; n: number } | null>(null)
  const editingLocation = locations?.find((l) => l.spaces.some((s) => s.id === editing?.booking.spaceId)) ?? null
  const closures = useCatalogClosures(editingLocation?.id ?? null)
  const error = actionError ?? loadError

  const run: RunAction = async (action, message) => {
    setError(null)
    setOk(null)
    try {
      await action()
      setOk(message)
      reload()
    } catch (err) {
      setError(err)
    }
  }

  function edit(b: MyBooking) {
    const start = zonedParts(new Date(b.start), b.timezone)
    setOk(null)
    setEditing({
      booking: b,
      n: Date.now(),
      draft: {
        spaceId: b.spaceId,
        date: start.date,
        start: start.time,
        end: zonedParts(new Date(b.end), b.timezone).time,
        reason: b.reason,
        bookingId: b.id,
      },
    })
  }

  return (
    <Page>
      <PageTitle title="Mis reservas" />
      <div className="grid gap-3">
        <ErrorMessage error={error} />
        <OkMessage text={ok} />
        {editing && editingLocation && (
          <BookingForm
            key={editing.n}
            location={editingLocation}
            closures={closures}
            draft={editing.draft}
            onClose={() => setEditing(null)}
            onBooked={() => {
              setEditing(null)
              setOk('Reserva modificada')
              reload()
            }}
          />
        )}
        {bookings === null && !error && <Loading />}
        {bookings?.length === 0 && (
          <EmptyState title="No tienes reservas próximas.">
            <p>Cuando reserves una sala, aparecerá aquí para que puedas gestionarla.</p>
            <Button onClick={onGoToCalendar}>Reservar una sala</Button>
          </EmptyState>
        )}
        <ul className="grid gap-3">
          {bookings?.map((b) => (
            <li key={b.id}>
              <Card as="div" className="transition-all duration-200 hover:shadow-md">
                <p className="text-base font-semibold text-slate-900">{b.spaceName}</p>
                <p className="mt-1 flex items-center gap-1.5 text-sm text-slate-500">
                  <MapPin className="size-4" aria-hidden="true" />
                  {b.locationName}
                </p>
                <p className="mt-1 flex items-center gap-1.5 text-sm text-slate-700">
                  <Clock className="size-4 text-slate-500" aria-hidden="true" />
                  <span>
                    {formatInZone(b.start, b.timezone)} → {zonedParts(new Date(b.end), b.timezone).time}
                  </span>
                </p>
                {b.reason && <p className="mt-1 text-sm text-slate-500">{b.reason}</p>}
                <BookingActions booking={b} run={run} onEdit={locations ? () => edit(b) : undefined} />
              </Card>
            </li>
          ))}
        </ul>
      </div>
    </Page>
  )
}
