import { MouseEvent, useEffect, useCallback, useMemo, useRef, useState } from 'react'
import { CalendarOff, ChevronLeft, ChevronRight, Clock, Info, Plus, User } from 'lucide-react'
import { closedRanges, closuresOn } from '@/domain/booking/availability'
import { SLOT_MINUTES } from '@/domain/shared/time'
import type { CalendarEntry } from '@/domain/booking/model'
import {
  addDays,
  DAYS,
  formatDate,
  formatInZone,
  hhmm,
  mondayOf,
  minutesOf,
  weekdayIndex,
  summarizeHours,
  zonedParts,
} from '@/domain/shared/time'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import { Button, Card, EmptyState, Field, Loading, Muted, Page, PageTitle, Select } from '@/adapters/in/ui/kit'
import BookingActions, { type RunAction } from '../components/BookingActions'
import CalendarEvent, { eventClass, eventLabel, type EventDetail } from '../components/CalendarEvent'
import DayTimeline, { type TimelineEntry } from '../components/DayTimeline'
import { useCalendar } from '../hooks/useCalendar'
import { useCatalog } from '../hooks/useCatalog'
import { useCatalogClosures } from '../hooks/useCatalogClosures'
import { useCatalogRecurringClosures } from '../hooks/useCatalogRecurringClosures'
import EditScopeDialog from '../components/EditScopeDialog'
import type { EditScope } from '@/domain/booking/command'
import BookingForm, { type BookingDraft } from './BookingForm'

const HOUR_PX = 48
const PALETTE = 8

interface Placed {
  entry: CalendarEntry
  day: number
  startMin: number
  endMin: number
  lane: number
  lanes: number
}

/** Coloca cada reserva en su día y reparte en carriles las que se solapan (distintas salas a la vez). */
function place(entries: readonly CalendarEntry[], weekDates: string[], timeZone: string): Placed[] {
  const placed: Placed[] = []
  for (let day = 0; day < weekDates.length; day++) {
    const items = entries
      .map((entry) => {
        const s = zonedParts(new Date(entry.start), timeZone)
        const e = zonedParts(new Date(entry.end), timeZone)
        if (s.date !== weekDates[day]) return null
        const endMin = e.date === s.date ? minutesOf(e.time) : 24 * 60
        return { entry, day, startMin: minutesOf(s.time), endMin, lane: 0, lanes: 1 }
      })
      .filter((x): x is Placed => x !== null)
      .sort((a, b) => a.startMin - b.startMin || a.endMin - b.endMin)

    let cluster: Placed[] = []
    let laneEnds: number[] = []
    const flush = () => {
      cluster.forEach((p) => (p.lanes = laneEnds.length))
      placed.push(...cluster)
      cluster = []
      laneEnds = []
    }
    for (const item of items) {
      if (cluster.length && item.startMin >= Math.max(...laneEnds)) flush()
      let lane = laneEnds.findIndex((end) => end <= item.startMin)
      if (lane === -1) {
        lane = laneEnds.length
        laneEnds.push(item.endMin)
      } else {
        laneEnds[lane] = item.endMin
      }
      item.lane = lane
      cluster.push(item)
    }
    flush()
  }
  return placed
}

function useWide(): boolean {
  const query = '(min-width: 720px)'
  const [wide, setWide] = useState(() => window.matchMedia(query).matches)
  useEffect(() => {
    const mq = window.matchMedia(query)
    const listener = () => setWide(mq.matches)
    mq.addEventListener('change', listener)
    return () => mq.removeEventListener('change', listener)
  }, [])
  return wide
}

export default function Calendar() {
  const { locations, error: catalogError } = useCatalog()
  const [chosenLocationId, setLocationId] = useState<number | null>(null)
  const [spaceFilter, setSpaceFilter] = useState<number | 'all'>('all')
  const [weekOffset, setWeekOffset] = useState(0)
  const [view, setView] = useState<'week' | 'day'>('week')
  const [dayChoice, setDayChoice] = useState<string | null>(null)
  const [selected, setSelected] = useState<CalendarEntry | null>(null)
  const [askScope, setAskScope] = useState(false)
  const [draft, setDraft] = useState<(BookingDraft & { n: number }) | null>(null)
  const [reload, setReload] = useState(0)
  const [error, setError] = useState<unknown>(null)
  const [ok, setOk] = useState<string | null>(null)
  const wide = useWide()
  const panelRef = useRef<HTMLDivElement>(null)

  const locationId = chosenLocationId ?? locations?.[0]?.id ?? null

  const location = locations?.find((l) => l.id === locationId) ?? null
  const timeZone = location?.timezone ?? 'Europe/Madrid'
  const today = zonedParts(new Date(), timeZone).date
  const day = dayChoice ?? today
  const monday = addDays(mondayOf(today), weekOffset * 7)
  const weekDates = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(monday, i)), [monday])

  const closures = useCatalogClosures(location?.id ?? null)
  const recurringClosures = useCatalogRecurringClosures(location?.id ?? null)
  const { entries, error: calendarError } = useCalendar({
    locationId: location?.id ?? null,
    timezone: timeZone,
    spaceId: spaceFilter === 'all' ? null : spaceFilter,
    firstDate: view === 'day' ? day : monday,
    days: view === 'day' ? 1 : 7,
    reloadKey: reload,
  })
  // Una carga correcta limpia los avisos anteriores (p. ej. «el sitio está cerrado a las…»).
  useEffect(() => setError(null), [entries])

  // El panel (formulario o detalle) aparece encima del calendario: se lleva ahí el foco para teclado y lectores.
  useEffect(() => {
    if (draft || selected) panelRef.current?.focus({ preventScroll: false })
  }, [draft, selected])

  const placed = useMemo(
    () => (location ? place(entries, weekDates, location.timezone) : []),
    [entries, weekDates, location],
  )

  // Rango visible: del primer apertura al último cierre de la semana (8–22 si no hay horario), ampliado a las reservas.
  const { gridStart, gridEnd } = useMemo(() => {
    const times = (location?.openingHours ?? []).flatMap((s) => [minutesOf(s.open), minutesOf(s.close)])
    placed.forEach((p) => times.push(p.startMin, p.endMin))
    const min = times.length ? Math.min(...times) : 8 * 60
    const max = times.length ? Math.max(...times) : 22 * 60
    return { gridStart: Math.floor(min / 60) * 60, gridEnd: Math.ceil(max / 60) * 60 }
  }, [location, placed])

  const dayEntries: TimelineEntry[] = useMemo(() => {
    if (!location) return []
    return entries.flatMap((entry) => {
      const s = zonedParts(new Date(entry.start), location.timezone)
      const e = zonedParts(new Date(entry.end), location.timezone)
      if (s.date !== day) return []
      return [{ entry, startMin: minutesOf(s.time), endMin: e.date === s.date ? minutesOf(e.time) : 24 * 60 }]
    })
  }, [entries, day, location])

  const dayIndex = weekdayIndex(day)
  const dayClosedBounds = useMemo(() => {
    const slots = (location?.openingHours ?? [])
      .filter((s) => s.day === DAYS[dayIndex].day)
      .flatMap((s) => [minutesOf(s.open), minutesOf(s.close)])
    dayEntries.forEach((p) => slots.push(p.startMin, p.endMin))
    const min = slots.length ? Math.min(...slots) : 8 * 60
    const max = slots.length ? Math.max(...slots) : 22 * 60
    return { start: Math.floor(min / 60) * 60, end: Math.max(Math.ceil(max / 60) * 60, Math.floor(min / 60) * 60 + 60) }
  }, [location, dayIndex, dayEntries])

  const spaceName = useCallback(
    (id: number) => location?.spaces.find((s) => s.id === id)?.name ?? 'Sala',
    [location],
  )
  const spaceColor = useCallback(
    (id: number) => Math.max(0, location?.spaces.findIndex((s) => s.id === id) ?? 0) % PALETTE,
    [location],
  )

  const run: RunAction = async (action, message) => {
    setError(null)
    setOk(null)
    try {
      await action()
      setOk(message)
      setSelected(null)
      setReload((n) => n + 1)
    } catch (err) {
      setError(err)
    }
  }

  function openForm(date?: string, start?: string, space?: number) {
    if (!location || location.spaces.length === 0) return
    setSelected(null)
    setOk(null)
    setDraft({
      spaceId: space ?? (spaceFilter === 'all' ? location.spaces[0].id : spaceFilter),
      date,
      start,
      n: Date.now(),
    })
  }

  /** Aviso si a esa hora el sitio no abre (horario habitual o cierre puntual); null si se puede reservar. */
  function closedMessage(date: string, minute: number, hoursClosed: [number, number][]): string | null {
    if (hoursClosed.some(([a, b]) => minute >= a && minute < b)) return `El sitio está cerrado a las ${hhmm(minute)} ese día.`
    const closure = closuresOn(closures, recurringClosures, date, timeZone).find((c) => minute >= c.start && minute < c.end)
    if (!closure) return null
    return `El sitio está cerrado a las ${hhmm(minute)} ese día${closure.reason ? ` (${closure.reason})` : ' por un cierre'}.`
  }

  function onColumnClick(dayIndex: number, e: MouseEvent<HTMLDivElement>) {
    if (weekDates[dayIndex] < today) return
    const y = e.clientY - e.currentTarget.getBoundingClientRect().top
    const minute = gridStart + Math.floor(((y / HOUR_PX) * 60) / SLOT_MINUTES) * SLOT_MINUTES
    if (!location) return
    // En horas cerradas no se reserva: se avisa en vez de abrir un formulario que no podría completarse.
    const closedNote = closedMessage(weekDates[dayIndex], minute, closedRanges(location, dayIndex, gridStart, gridEnd))
    if (closedNote) {
      setDraft(null)
      setOk(null)
      setError(new Error(closedNote))
      return
    }
    setError(null)
    openForm(weekDates[dayIndex], hhmm(Math.min(Math.max(minute, 0), 23 * 60 + 30)))
  }

  function onTimelineSlot(spaceId: number, minute: number) {
    if (!location) return
    const closedNote = closedMessage(day, minute, closedRanges(location, dayIndex, dayClosedBounds.start, dayClosedBounds.end))
    if (closedNote) {
      setDraft(null)
      setOk(null)
      setError(new Error(closedNote))
      return
    }
    setError(null)
    openForm(day, hhmm(minute), spaceId)
  }

  function editSelected() {
    if (!location || !selected?.id) return
    if (selected.recurring) setAskScope(true)
    else openEdit()
  }

  function openEdit(scope?: EditScope) {
    if (!location || !selected?.id) return
    const start = zonedParts(new Date(selected.start), location.timezone)
    setDraft({
      spaceId: selected.spaceId,
      date: start.date,
      start: start.time,
      end: zonedParts(new Date(selected.end), location.timezone).time,
      reason: selected.reason ?? undefined,
      color: selected.color,
      emoji: selected.emoji,
      bookingId: selected.id,
      recurring: selected.recurring,
      scope,
      n: Date.now(),
    })
    setSelected(null)
    setAskScope(false)
    setOk(null)
  }

  function selectEntry(entry: CalendarEntry) {
    setDraft(null)
    setOk(null)
    setSelected(entry)
  }

  if (catalogError && !locations) {
    return (
      <Page width="wide">
        <PageTitle title="Calendario" />
        <ErrorMessage error={catalogError} />
      </Page>
    )
  }
  if (!locations) {
    return (
      <Page width="wide">
        <PageTitle title="Calendario" />
        <Loading label="Cargando calendario…" rows={4} />
      </Page>
    )
  }
  if (!location) {
    return (
      <Page width="wide">
        <PageTitle title="Calendario" />
        <EmptyState title="Todavía no hay lugares disponibles.">
          <p>Cuando un administrador cree un lugar con salas, podrás reservar aquí.</p>
        </EmptyState>
      </Page>
    )
  }

  const weekLabel =
    `${formatDate(weekDates[0], { day: 'numeric', month: 'short' })} – ` +
    formatDate(weekDates[6], { day: 'numeric', month: 'short', year: 'numeric' })

  const detailOf = (p: Placed): EventDetail => ({
    emoji: p.entry.emoji,
    time: `${hhmm(p.startMin)}–${hhmm(p.endMin)}`,
    bookedBy: p.entry.bookedBy,
    reason: p.entry.reason,
    room: spaceName(p.entry.spaceId),
  })

  const isSelected = (e: CalendarEntry) => selected?.spaceId === e.spaceId && selected?.start === e.start

  const gridHeight = ((gridEnd - gridStart) / 60) * HOUR_PX

  return (
    <Page width="wide">
      <PageTitle title="Calendario" />

      <Card as="div" className="cal-filters grid gap-4 sm:grid-cols-2">
        <Field label="Sitio">
          <Select
            value={location.id}
            onChange={(e) => {
              setLocationId(Number(e.target.value))
              setSpaceFilter('all')
              setSelected(null)
              setDraft(null)
            }}
          >
            {locations.map((l) => (
              <option key={l.id} value={l.id}>
                {l.name}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Sala">
          <Select
            value={spaceFilter}
            onChange={(e) => {
              setSpaceFilter(e.target.value === 'all' ? 'all' : Number(e.target.value))
              setSelected(null)
            }}
          >
            <option value="all">Todas las salas</option>
            {location.spaces.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </Select>
        </Field>
      </Card>
      <p className="mt-3 flex items-center gap-1.5 text-sm text-slate-500">
        <Clock className="size-4" aria-hidden="true" />
        {summarizeHours(location.openingHours)}
      </p>

      <div role="group" aria-label="Tipo de vista" className="mt-4 inline-flex rounded-xl bg-slate-200/70 p-1">
        {(['week', 'day'] as const).map((v) => (
          <button
            key={v}
            type="button"
            aria-pressed={view === v}
            onClick={() => {
              setView(v)
              setSelected(null)
            }}
            className={`min-h-9 rounded-lg px-4 text-sm font-medium transition-colors ${
              view === v ? 'bg-white text-brand-700 shadow-sm' : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            {v === 'week' ? 'Semana' : 'Día'}
          </button>
        ))}
      </div>

      <div className="weeknav my-4 flex flex-wrap items-center gap-2">
        <Button
          variant="secondary"
          className="w-11 px-0!"
          onClick={() => (view === 'day' ? setDayChoice(addDays(day, -1)) : setWeekOffset((n) => n - 1))}
          icon={<ChevronLeft className="size-5" aria-hidden="true" />}
        >
          <span className="sr-only">{view === 'day' ? 'Día anterior' : 'Semana anterior'}</span>
        </Button>
        <Button
          variant="secondary"
          onClick={() => {
            setWeekOffset(0)
            setDayChoice(null)
          }}
          disabled={view === 'day' ? day === today : weekOffset === 0}
        >
          Hoy
        </Button>
        <Button
          variant="secondary"
          className="w-11 px-0!"
          onClick={() => (view === 'day' ? setDayChoice(addDays(day, 1)) : setWeekOffset((n) => n + 1))}
          icon={<ChevronRight className="size-5" aria-hidden="true" />}
        >
          <span className="sr-only">{view === 'day' ? 'Día siguiente' : 'Semana siguiente'}</span>
        </Button>
        {view === 'day' ? (
          <div className="order-last w-full sm:order-none sm:w-auto sm:flex-1">
            <Field label="Día">
              <input
                type="date"
                value={day}
                onChange={(e) => e.target.value && setDayChoice(e.target.value)}
                className="min-h-11 w-full rounded-xl border border-slate-300 bg-white px-3 text-slate-900 sm:max-w-56"
              />
            </Field>
            <p aria-live="polite" className="mt-1 text-sm text-slate-600 first-letter:uppercase">
              {formatDate(day, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}
            </p>
          </div>
        ) : (
          <h2
            aria-live="polite"
            className="order-last w-full text-center text-lg font-semibold text-slate-900 sm:order-none sm:w-auto sm:flex-1"
          >
            {weekLabel}
          </h2>
        )}
        <Button
          onClick={() => openForm()}
          disabled={location.spaces.length === 0}
          icon={<Plus className="size-4" aria-hidden="true" />}
          className="ml-auto"
        >
          Nueva reserva
        </Button>
      </div>

      <div className="grid gap-3">
        <ErrorMessage error={error ?? calendarError} />
        <OkMessage text={ok} />
      </div>

      {askScope && (
        <EditScopeDialog
          onCancel={() => setAskScope(false)}
          onConfirm={(scope) => {
            setAskScope(false)
            openEdit(scope)
          }}
        />
      )}

      {draft && (
        <div ref={panelRef} tabIndex={-1} className="my-4">
          <BookingForm
            key={draft.n}
            location={location}
            closures={closures}
            recurringClosures={recurringClosures}
            draft={draft}
            onClose={() => setDraft(null)}
            onBooked={(count) => {
              setDraft(null)
              setOk(
                draft.bookingId !== undefined
                  ? 'Reserva modificada'
                  : count > 1
                    ? `Serie confirmada: ${count} reservas`
                    : 'Reserva confirmada',
              )
              setReload((n) => n + 1)
            }}
          />
        </div>
      )}

      {selected && (
        <div ref={panelRef} tabIndex={-1} className="my-4">
          <Card aria-labelledby="entry-title" className="grid gap-1">
            <h2 id="entry-title" className="text-lg font-semibold text-slate-900">
              {selected.emoji && (
                <span className="mr-1.5" aria-label={`Emoji ${selected.emoji}`} role="img">
                  {selected.emoji}
                </span>
              )}
              {spaceName(selected.spaceId)}
            </h2>
            <p className="flex items-center gap-1.5 text-slate-700">
              <Clock className="size-4 text-slate-500" aria-hidden="true" />
              <span>
                {formatInZone(selected.start, location.timezone)} →{' '}
                {zonedParts(new Date(selected.end), location.timezone).time}
              </span>
            </p>
            <p className="flex items-center gap-1.5 text-slate-700">
              <User className="size-4 text-slate-500" aria-hidden="true" />
              <span>Reservada por {selected.bookedBy}</span>
            </p>
            {selected.reason && <Muted className="break-words">{selected.reason}</Muted>}
            {selected.manageable && selected.id ? (
              <BookingActions
                booking={{
                  id: selected.id,
                  start: selected.start,
                  end: selected.end,
                  timezone: location.timezone,
                  recurring: selected.recurring,
                }}
                run={run}
                onEdit={editSelected}
              />
            ) : null}
            <div className="mt-3">
              <Button variant="ghost" className="-ml-3" onClick={() => setSelected(null)}>
                Cerrar
              </Button>
            </div>
          </Card>
        </div>
      )}

      {view === 'day' ? (
        <DayTimeline
          label={`Salas el ${formatDate(day, { weekday: 'long', day: 'numeric', month: 'long' })}`}
          spaces={location.spaces
            .filter((s) => spaceFilter === 'all' || s.id === spaceFilter)
            .map((s) => ({ id: s.id, name: s.name, color: spaceColor(s.id) }))}
          entries={dayEntries}
          gridStart={dayClosedBounds.start}
          gridEnd={dayClosedBounds.end}
          closed={closedRanges(location, dayIndex, dayClosedBounds.start, dayClosedBounds.end)}
          closures={closuresOn(closures, recurringClosures, day, timeZone)}
          pastUntil={
            day < today
              ? dayClosedBounds.end
              : day === today
                ? Math.min(
                    Math.max(minutesOf(zonedParts(new Date(), timeZone).time), dayClosedBounds.start),
                    dayClosedBounds.end,
                  )
                : dayClosedBounds.start
          }
          canBook={day >= today}
          isSelected={isSelected}
          onSlot={onTimelineSlot}
          onSelect={selectEntry}
        />
      ) : wide ? (
        <div
          className="cal overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm shadow-slate-900/5"
          role="group"
          aria-label={`Calendario semanal, ${weekLabel}`}
        >
          <div className="cal-row cal-head grid grid-cols-[3.5rem_repeat(7,minmax(0,1fr))] border-b border-slate-200 bg-slate-50">
            <div />
            {weekDates.map((d, i) => (
              <div
                key={d}
                className={`cal-day-head border-l border-slate-200 px-1 py-2.5 text-center text-sm ${
                  d === today ? 'bg-brand-100 font-semibold text-brand-900' : 'text-slate-600'
                }`}
                aria-current={d === today ? 'date' : undefined}
              >
                {DAYS[i].short} <strong className="font-bold">{formatDate(d, { day: 'numeric' })}</strong>
              </div>
            ))}
          </div>
          <div
            className="cal-row cal-body grid grid-cols-[3.5rem_repeat(7,minmax(0,1fr))]"
            style={{ ['--hour' as string]: `${HOUR_PX}px` }}
          >
            <div className="cal-hours relative text-xs text-slate-500" aria-hidden="true" style={{ height: gridHeight }}>
              {Array.from({ length: (gridEnd - gridStart) / 60 }, (_, i) => (
                <span
                  key={i}
                  className={`absolute right-1.5 ${i === 0 ? '' : '-translate-y-1/2'}`}
                  style={{ top: i * HOUR_PX }}
                >
                  {hhmm(gridStart + i * 60)}
                </span>
              ))}
            </div>
            {weekDates.map((d, dayIndex) => {
              const nowMin = minutesOf(zonedParts(new Date(), timeZone).time)
              const pastUntil =
                d < today ? gridEnd : d === today ? Math.min(Math.max(nowMin, gridStart), gridEnd) : gridStart
              return (
                <div
                  key={d}
                  className="cal-col cursor-pointer"
                  style={{ height: gridHeight }}
                  onClick={(e) => onColumnClick(dayIndex, e)}
                >
                  {pastUntil > gridStart && (
                    <div className="cal-past" style={{ top: 0, height: ((pastUntil - gridStart) / 60) * HOUR_PX }} />
                  )}
                  {closedRanges(location, dayIndex, gridStart, gridEnd).map(([a, b]) => (
                    <div
                      key={a}
                      className="cal-closed"
                      style={{ top: ((a - gridStart) / 60) * HOUR_PX, height: ((b - a) / 60) * HOUR_PX }}
                    />
                  ))}
                  {closuresOn(closures, recurringClosures, d, timeZone)
                    .filter((c) => c.end > gridStart && c.start < gridEnd)
                    .map((c) => {
                      const from = Math.max(c.start, gridStart)
                      const to = Math.min(c.end, gridEnd)
                      return (
                        <div
                          key={`${c.start}-${c.end}`}
                          className="cal-closure"
                          title={c.reason ? `Cierre: ${c.reason}` : 'Cierre'}
                          style={{ top: ((from - gridStart) / 60) * HOUR_PX, height: ((to - from) / 60) * HOUR_PX }}
                        >
                          {c.reason}
                        </div>
                      )
                    })}
                  {placed
                    .filter((p) => p.day === dayIndex)
                    .map((p) => (
                      <CalendarEvent
                        key={`${p.entry.spaceId}-${p.entry.start}`}
                        detail={detailOf(p)}
                        showRoom
                        className={eventClass(spaceColor(p.entry.spaceId), p.entry.color, p.entry.manageable)}
                        selected={isSelected(p.entry)}
                        style={{
                          top: ((p.startMin - gridStart) / 60) * HOUR_PX,
                          height: Math.max(((p.endMin - p.startMin) / 60) * HOUR_PX, 20),
                          left: `${(p.lane / p.lanes) * 100}%`,
                          width: `${100 / p.lanes}%`,
                        }}
                        onClick={(e) => {
                          e.stopPropagation()
                          selectEntry(p.entry)
                        }}
                      />
                    ))}
                </div>
              )
            })}
          </div>
        </div>
      ) : (
        <div className="cal-list grid gap-3">
          {weekDates.map((d, dayIndex) => {
            const dayEntries = placed.filter((p) => p.day === dayIndex).sort((a, b) => a.startMin - b.startMin)
            const dayName = formatDate(d, { weekday: 'long', day: 'numeric', month: 'short' })
            return (
              <Card key={d} aria-labelledby={`day-${d}`} className={`p-4 ${d === today ? 'ring-2 ring-brand-200' : ''}`}>
                <div className="flex items-center justify-between gap-2">
                  <h3
                    id={`day-${d}`}
                    aria-current={d === today ? 'date' : undefined}
                    className="text-base font-semibold capitalize text-slate-900"
                  >
                    {dayName}
                    {d === today && ' (hoy)'}
                  </h3>
                  {d >= today && (
                    <Button
                      variant="secondary"
                      aria-label={`Reservar el ${dayName}`}
                      onClick={() => openForm(d)}
                      icon={<Plus className="size-4" aria-hidden="true" />}
                    >
                      Reservar
                    </Button>
                  )}
                </div>
                {closuresOn(closures, recurringClosures, d, timeZone).map((c) => (
                  <p
                    key={`${c.start}-${c.end}`}
                    className="mt-2 flex items-start gap-1.5 rounded-lg bg-amber-50 px-2.5 py-1.5 text-sm text-amber-900"
                  >
                    <CalendarOff className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
                    <span>
                      Cerrado {hhmm(c.start)}–{hhmm(c.end)}
                      {c.reason ? `: ${c.reason}` : ' por un cierre'}
                    </span>
                  </p>
                ))}
                {dayEntries.length === 0 ? (
                  <Muted className="mt-2">Sin reservas.</Muted>
                ) : (
                  <ul className="mt-3 grid gap-2">
                    {dayEntries.map((p) => (
                      <li key={`${p.entry.spaceId}-${p.entry.start}`}>
                        <button
                          type="button"
                          aria-label={eventLabel(detailOf(p))}
                          className={`${eventClass(spaceColor(p.entry.spaceId), p.entry.color, p.entry.manageable, 'day-card')} grid min-h-11 w-full gap-0.5 rounded-xl border border-slate-200 bg-white p-3 text-left text-sm text-slate-900 transition-all duration-200 hover:shadow-md active:scale-[0.99]`}
                          onClick={() => selectEntry(p.entry)}
                        >
                          <strong>
                            {p.entry.emoji && (
                              <span className="mr-1" aria-hidden="true">
                                {p.entry.emoji}
                              </span>
                            )}
                            {spaceName(p.entry.spaceId)}
                          </strong>
                          <span>
                            {hhmm(p.startMin)}–{hhmm(p.endMin)}
                          </span>
                          <span>{p.entry.bookedBy}</span>
                          {p.entry.reason && <span className="break-words text-slate-700">{p.entry.reason}</span>}
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            )
          })}
        </div>
      )}

      <p className="mt-4 flex items-start gap-1.5 text-sm text-slate-500">
        <Info className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
        <span>
          Las reservas con trazo continuo son tuyas (o puedes gestionarlas); las de trazo discontinuo son de otras
          personas. La franja lateral indica la sala.
          {(wide || view === 'day') && ' Pulsa un hueco libre para reservar.'}
        </span>
      </p>
      {(wide || view === 'day') && (
        <ul className="cal-legend mt-2 flex flex-wrap gap-x-6 gap-y-2 text-sm text-slate-600" aria-label="Leyenda de colores">
          <li className="flex items-center gap-2">
            <span className="swatch open" aria-hidden="true" /> Abierto: se puede reservar
          </li>
          <li className="flex items-center gap-2">
            <span className="swatch closed" aria-hidden="true" /> Cerrado
          </li>
          <li className="flex items-center gap-2">
            <span className="swatch closure" aria-hidden="true" /> Cierre puntual (festivo, obras…)
          </li>
          <li className="flex items-center gap-2">
            <span className="swatch past" aria-hidden="true" /> Ya pasó
          </li>
        </ul>
      )}
    </Page>
  )
}
