import { FormEvent, useState } from 'react'
import type { BookingColor } from '@/domain/booking/bookingColor'
import { endOptions, normalizeRange, openSlots, startOptions } from '@/domain/booking/availability'
import type { CatalogClosure, CatalogLocation, CatalogRecurringClosure } from '@/domain/location/model'
import { addDays, DAYS, formatDate, hhmm, nextSlotStart, summarizeHours, weekdayIndex, zonedInstant, zonedParts } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import TimeSelect from '@/adapters/in/ui/components/TimeSelect'
import { Button, Card, Field, Input, Muted, Select } from '@/adapters/in/ui/kit'
import CheckOption from '../components/CheckOption'
import ColorPicker from '../components/ColorPicker'
import EmojiPicker from '../components/EmojiPicker'
import RecurrenceFields from '../components/RecurrenceFields'
import { useAgenda } from '../hooks/useAgenda'
import { useRecurrenceDraft } from '../hooks/useRecurrenceDraft'

export interface BookingDraft {
  spaceId: number
  date?: string
  start?: string
  /** Solo al modificar una reserva existente: su fin, su motivo y su id. */
  end?: string
  reason?: string
  bookingId?: number
  /** Personalización actual de la reserva (al modificar). */
  color?: BookingColor
  emoji?: string
  /** Solo al modificar: la reserva forma parte de una serie (se ofrece aplicar el estilo a las siguientes). */
  recurring?: boolean
}

/** Formulario de reserva dentro de un lugar: sala, día y tramo en pasos de 15 minutos, dentro del horario. */
export default function BookingForm({
  location: baseLocation,
  closures,
  recurringClosures,
  draft,
  onClose,
  onBooked,
}: {
  location: CatalogLocation
  /** Cierres puntuales del lugar: sus horas no se ofrecen. */
  closures?: readonly CatalogClosure[]
  recurringClosures?: readonly CatalogRecurringClosure[]
  draft: BookingDraft
  onClose: () => void
  onBooked: (count: number) => void
}) {
  // "Hoy" y "ahora" son los del lugar, no los del navegador: nunca se ofrece una fecha ni una hora pasadas.
  const { createBooking, createRecurringBooking, updateBooking, updateBookingSeriesStyle } = useUseCases()
  const location = { ...baseLocation, closures, recurringClosures }
  const editing = draft.bookingId !== undefined
  const now = new Date()
  const today = nextSlotStart(location.timezone, now).date
  const [spaceId, setSpaceId] = useState(draft.spaceId)
  const space = location.spaces.find((s) => s.id === spaceId) ?? location.spaces[0]

  const [initial] = useState(() => {
    let date = draft.date && draft.date >= today ? draft.date : today
    // Si ese día ya no hay horas disponibles (p. ej. hoy tras el cierre), se propone el siguiente día con hueco.
    for (let i = 0; i < 14 && startOptions(location, space, date, today, now).length === 0; i++) date = addDays(date, 1)
    return { date, ...normalizeRange(location, space, date, today, now, draft.start ?? '', draft.end ?? '') }
  })
  const [date, setDate] = useState(initial.date)
  const [start, setStart] = useState(initial.start)
  const [end, setEnd] = useState(initial.end)
  const [reason, setReason] = useState(draft.reason ?? '')
  const [color, setColor] = useState<BookingColor | null>(draft.color ?? null)
  const [emoji, setEmoji] = useState<string | null>(draft.emoji ?? null)
  const [styleSeries, setStyleSeries] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)
  const [reloadAgenda, setReloadAgenda] = useState(0)
  const recurrence = useRecurrenceDraft(date)
  const agenda = useAgenda(space?.id, date, location.timezone, reloadAgenda)
  // Al modificar, el hueco de la propia reserva no cuenta como ocupado.
  const ownStart = editing && draft.date && draft.start ? zonedInstant(draft.date, draft.start, location.timezone).getTime() : null
  const busySlots = agenda.filter((b) => new Date(b.start).getTime() !== ownStart)

  const starts = startOptions(location, space, date, today, now)
  const ends = start ? endOptions(location, space, date, start) : []
  const closedAllDay = openSlots(location, date).length === 0

  function apply(next: { start: string; end: string }) {
    setStart(next.start)
    setEnd(next.end)
  }

  function changeSpace(id: number) {
    setSpaceId(id)
    const nextSpace = location.spaces.find((s) => s.id === id)
    if (nextSpace) apply(normalizeRange(location, nextSpace, date, today, now, start, end))
  }

  function changeDate(value: string) {
    // Una fecha pasada (escrita a mano) se corrige a hoy; las horas se ajustan al horario de ese día.
    const next = value && value < today ? today : value
    if (!next) return
    setDate(next)
    apply(normalizeRange(location, space, next, today, now, start, end))
  }

  function changeStart(value: string) {
    setStart(value)
    const valid = endOptions(location, space, date, value)
    setEnd(valid.includes(end) ? end : (valid[0] ?? ''))
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setBusy(true)
    try {
      const from = zonedInstant(date, start, location.timezone)
      const to = zonedInstant(date, end, location.timezone)
      const command = { spaceId: space.id, start: from, end: to, reason, color, emoji }
      let count = 1
      if (draft.bookingId !== undefined) {
        await updateBooking.execute({ ...command, bookingId: draft.bookingId })
        if (draft.recurring && styleSeries) {
          await updateBookingSeriesStyle.execute({ bookingId: draft.bookingId, reason, color, emoji })
        }
      } else if (recurrence.repeat) {
        count = (await createRecurringBooking.execute({ ...command, pattern: recurrence.pattern })).length
      } else {
        await createBooking.execute(command)
      }
      setReloadAgenda((n) => n + 1)
      onBooked(count)
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  const dayName = DAYS[weekdayIndex(date)].long
  const hoursToday = openSlots(location, date)
    .map(([o, c]) => `${hhmm(o)}–${hhmm(c)}`)
    .join(', ')

  return (
    <Card aria-labelledby="booking-form-title" className="border-brand-200 ring-4 ring-brand-600/5">
      <h2 id="booking-form-title" className="text-lg font-semibold text-slate-900">
        {editing ? 'Modificar reserva en' : 'Nueva reserva en'} {location.name}
      </h2>
      <Muted className="mt-1">{summarizeHours(location.openingHours)}</Muted>
      <form onSubmit={submit} className="mt-4 grid gap-4">
        <Field label="Sala">
          <Select value={space.id} onChange={(e) => changeSpace(Number(e.target.value))}>
            {location.spaces.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Fecha">
          <Input type="date" value={date} min={today} onChange={(e) => changeDate(e.target.value)} required />
        </Field>
        <p
          className={`text-sm ${closedAllDay || starts.length === 0 ? 'font-medium text-amber-800' : 'text-slate-500'}`}
          aria-live="polite"
        >
          {closedAllDay
            ? `El sitio está cerrado los ${dayName.toLowerCase()}s: elige otro día.`
            : starts.length === 0
              ? `Hoy ya no quedan horas disponibles (el sitio abre ${hoursToday}): elige otro día.`
              : `Horario del ${dayName.toLowerCase()}: ${hoursToday}.`}
        </p>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Desde">
            <TimeSelect value={start} options={starts} onChange={changeStart} />
          </Field>
          <Field label="Hasta">
            <TimeSelect value={end} options={ends} onChange={setEnd} />
          </Field>
        </div>
        <Field label="Motivo (opcional)">
          <Input value={reason} maxLength={255} onChange={(e) => setReason(e.target.value)} aria-describedby="reason-help" />
        </Field>
        <p id="reason-help" className="-mt-2 text-sm text-slate-500">
          El motivo, el color y el emoji los verá cualquier persona que consulte el calendario.
        </p>
        <ColorPicker value={color} onChange={setColor} />
        <EmojiPicker value={emoji} onChange={setEmoji} />
        <div className="grid gap-1.5">
          <span className="text-sm font-semibold text-slate-700">Vista previa</span>
          <div className={`cal-preview ${color ? `bc-${color} styled mine` : ''}`}>
            {emoji && <span aria-hidden="true">{emoji}</span>}
            <span className="font-semibold">
              {start && end ? `${start}–${end}` : 'Horario'}
            </span>
            <span className="min-w-0 truncate">{reason || 'Motivo'}</span>
          </div>
        </div>
        {editing && draft.recurring && (
          <CheckOption
            checked={styleSeries}
            onChange={setStyleSeries}
            title="Aplicar motivo, color y emoji a esta y a las siguientes"
            description="Las siguientes reservas de la serie que aún no han empezado tomarán estos valores. Su día, hora y sala no cambian."
          />
        )}
        {!editing && <RecurrenceFields draft={recurrence} />}
        <Muted>
          Duración mínima: {space.minBookingMinutes} minutos. Las horas van de 15 en 15 minutos y dentro del horario del
          sitio.
        </Muted>
        <p className="rounded-xl bg-slate-50 px-3 py-2 text-sm text-slate-600" aria-live="polite">
          {busySlots.length === 0
            ? 'Esa sala está libre todo el día.'
            : 'Ocupada ese día: ' +
              busySlots
                .map(
                  (b) =>
                    `${zonedParts(new Date(b.start), location.timezone).time}–${zonedParts(new Date(b.end), location.timezone).time}`,
                )
                .join(', ')}
        </p>
        <ErrorMessage error={error} />
        <div className="flex flex-wrap gap-2">
          <Button type="submit" loading={busy} disabled={!start || !end || (!editing && recurrence.problem !== null)}>
            {editing ? 'Guardar cambios' : 'Reservar'}
          </Button>
          <Button variant="secondary" onClick={onClose}>
            Cerrar
          </Button>
        </div>
      </form>
    </Card>
  )
}
