import { useEffect, useMemo, useRef, useState } from 'react'
import type { MyBooking, MyBookingsStatus } from '@/domain/booking/model'
import { isManageable } from '@/domain/booking/model'
import {
  clearFilters,
  DEFAULT_MY_BOOKINGS_FILTER,
  hasActiveFilters,
  pageRange,
  isSpaceStillAvailable,
  toSearchQuery,
  toSpacesQuery,
  withFilter,
  withStatus,
  type MyBookingsFilter,
} from '@/domain/booking/myBookingsFilter'
import { zonedParts } from '@/domain/shared/time'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import { Button, Card, EmptyState, Loading, Page, PageTitle } from '@/adapters/in/ui/kit'
import BookingActions, { type RunAction } from '../components/BookingActions'
import BookingsFilters from '../components/BookingsFilters'
import BookingsTable from '../components/BookingsTable'
import Pagination from '../components/Pagination'
import Tabs from '../components/Tabs'
import { useCatalog } from '../hooks/useCatalog'
import { useCatalogClosures } from '../hooks/useCatalogClosures'
import { useCatalogRecurringClosures } from '../hooks/useCatalogRecurringClosures'
import { useDebouncedValue } from '../hooks/useDebouncedValue'
import { useMyBookingSpaces } from '../hooks/useMyBookingSpaces'
import { useMyBookingsSearch } from '../hooks/useMyBookingsSearch'
import EditScopeDialog from '../components/EditScopeDialog'
import type { EditScope } from '@/domain/booking/command'
import BookingForm, { type BookingDraft } from './BookingForm'

const STATUS_TABS: readonly { id: MyBookingsStatus; label: string }[] = [
  { id: 'UPCOMING', label: 'Próximas' },
  { id: 'PAST', label: 'Pasadas' },
  { id: 'CANCELLED', label: 'Canceladas' },
  { id: 'ALL', label: 'Todas' },
]

export default function MyBookings({ onGoToCalendar }: { onGoToCalendar: () => void }) {
  const { locations } = useCatalog()
  const [filter, setFilter] = useState<MyBookingsFilter>(DEFAULT_MY_BOOKINGS_FILTER)
  const [text, setText] = useState('')
  const debouncedText = useDebouncedValue(text)
  const [actionError, setError] = useState<unknown>(null)
  const [ok, setOk] = useState<string | null>(null)
  const [askScope, setAskScope] = useState<MyBooking | null>(null)
  const [editing, setEditing] = useState<{ booking: MyBooking; draft: BookingDraft; n: number } | null>(null)

  // Las fechas del filtro se leen en la zona horaria del lugar de la sala elegida (o del primero).
  const timeZone =
    locations?.find((l) => l.spaces.some((s) => s.id === filter.spaceId))?.timezone ?? locations?.[0]?.timezone ?? 'UTC'
  const query = toSearchQuery(filter, timeZone)
  const { result, error: loadError, loading, reload: reloadResults } = useMyBookingsSearch(query)
  const reload = () => {
    reloadResults()
    setSpacesVersion((v) => v + 1)
  }

  const editingLocation = locations?.find((l) => l.spaces.some((s) => s.id === editing?.booking.spaceId)) ?? null
  const closures = useCatalogClosures(editingLocation?.id ?? null)
  const recurringClosures = useCatalogRecurringClosures(editingLocation?.id ?? null)
  // Solo las salas con reservas propias que cumplen el resto de filtros (de todas las páginas, no solo la visible).
  const [spacesVersion, setSpacesVersion] = useState(0)
  const spaceOptions = useMyBookingSpaces(toSpacesQuery(filter, timeZone), spacesVersion)
  const groups = useMemo(() => {
    const byLocation = new Map<string, { id: number; name: string }[]>()
    for (const s of spaceOptions ?? []) {
      byLocation.set(s.locationName, [...(byLocation.get(s.locationName) ?? []), { id: s.spaceId, name: s.spaceName }])
    }
    return [...byLocation].map(([locationName, spaces]) => ({ locationName, spaces }))
  }, [spaceOptions])
  const resultsRef = useRef<HTMLDivElement>(null)
  const [spaceNotice, setSpaceNotice] = useState<string | null>(null)

  // Si la sala elegida ya no tiene reservas con los demás filtros, se quita del filtro y se avisa.
  useEffect(() => {
    if (spaceOptions && !isSpaceStillAvailable(filter.spaceId, spaceOptions.map((s) => ({ spaceId: s.spaceId })))) {
      setSpaceNotice('La sala elegida ya no tiene reservas con estos filtros: se muestran todas las salas.')
      setFilter((f) => withFilter(f, { spaceId: null }))
    }
  }, [spaceOptions, filter.spaceId])
  const error = actionError ?? loadError

  useEffect(() => {
    setFilter((f) => (f.text === debouncedText.trim() ? f : withFilter(f, { text: debouncedText.trim() })))
  }, [debouncedText])

  // Si tras cancelar la última reserva de la última página esta queda vacía, se retrocede.
  useEffect(() => {
    if (result && result.items.length === 0 && result.total > 0 && result.page > 0) {
      setFilter((f) => ({ ...f, page: pageRange({ ...result, count: 0 }).pages - 1 }))
    }
  }, [result])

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
    if (b.recurring) setAskScope(b)
    else openEdit(b)
  }

  function openEdit(b: MyBooking, scope?: EditScope) {
    setAskScope(null)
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
        color: b.color,
        emoji: b.emoji,
        bookingId: b.id,
        recurring: b.recurring,
        scope,
      },
    })
  }

  function clear() {
    setSpaceNotice(null)
    setText('')
    setFilter(clearFilters)
  }

  const now = new Date()
  const filtered = hasActiveFilters(filter)

  return (
    <Page width="wide">
      <PageTitle title="Reservas" />
      <div className="grid gap-4">
        <ErrorMessage error={error} />
        <OkMessage text={ok} />
        {spaceNotice && (
          <p role="status" className="rounded-xl bg-amber-50 px-3 py-2 text-sm font-medium text-amber-900">
            {spaceNotice}
          </p>
        )}
        {askScope && (
          <EditScopeDialog onCancel={() => setAskScope(null)} onConfirm={(scope) => openEdit(askScope, scope)} />
        )}
        {editing && editingLocation && (
          <BookingForm
            key={editing.n}
            location={editingLocation}
            closures={closures}
            recurringClosures={recurringClosures}
            draft={editing.draft}
            onClose={() => setEditing(null)}
            onBooked={() => {
              setEditing(null)
              setOk('Reserva modificada')
              reload()
            }}
          />
        )}
        <Tabs
          label="Estado de las reservas"
          idPrefix="my-bookings"
          tabs={STATUS_TABS}
          value={filter.status}
          onChange={(status) => setFilter((f) => withStatus(f, status))}
        >
          <div className="grid gap-4">
            <Card>
              <BookingsFilters
                filter={filter}
                text={text}
                groups={groups}
                onChange={(change) => {
                  setSpaceNotice(null)
                  setFilter((f) => withFilter(f, change))
                }}
                onText={setText}
                onClear={clear}
              />
            </Card>
            {result === null && !error && <Loading />}
            {result?.total === 0 && (
              <EmptyState title={filtered ? 'Ninguna reserva coincide con los filtros.' : 'No hay reservas en esta vista.'}>
                {filtered ? (
                  <Button variant="secondary" onClick={clear}>
                    Limpiar filtros
                  </Button>
                ) : (
                  filter.status === 'UPCOMING' && (
                    <>
                      <p>Cuando reserves una sala, aparecerá aquí para que puedas gestionarla.</p>
                      <Button onClick={onGoToCalendar}>Reservar una sala</Button>
                    </>
                  )
                )}
              </EmptyState>
            )}
            {result && result.items.length > 0 && (
              <div
                ref={resultsRef}
                tabIndex={-1}
                aria-label="Resultados"
                className={`outline-none ${loading ? 'opacity-60 transition-opacity' : 'transition-opacity'}`}
                aria-busy={loading}
              >
                <BookingsTable
                  bookings={result.items}
                  now={now}
                  newestFirst={filter.newestFirst}
                  onToggleSort={() => setFilter((f) => withFilter(f, { newestFirst: !f.newestFirst }))}
                  actions={(b) =>
                    isManageable(b, now) && (
                      <BookingActions booking={b} run={run} onEdit={locations ? () => edit(b) : undefined} inTable />
                    )
                  }
                />
              </div>
            )}
            {result && result.total > 0 && (
              <Pagination
                page={result.page}
                size={result.size}
                total={result.total}
                count={result.items.length}
                onPage={(page) => {
                  setFilter((f) => ({ ...f, page }))
                  resultsRef.current?.focus() // el foco vuelve al inicio de los resultados
                }}
                onSize={(size) => setFilter((f) => withFilter(f, { size }))}
              />
            )}
          </div>
        </Tabs>
      </div>
    </Page>
  )
}
