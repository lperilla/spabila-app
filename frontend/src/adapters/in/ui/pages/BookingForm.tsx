import { FormEvent, useEffect, useState } from 'react'
import type { ConflictPolicy, EditScope } from '@/domain/booking/command'
import { needsReview, type SeriesPreview } from '@/domain/booking/model'
import { DomainError } from '@/domain/shared/errors'
import type { BookingColor } from '@/domain/booking/bookingColor'
import { endOptions, normalizeRange, openSlots, startOptions } from '@/domain/booking/availability'
import type { CatalogClosure, CatalogLocation, CatalogRecurringClosure } from '@/domain/location/model'
import { addDays, DAYS, formatDate, hhmm, isOnSlotGrid, nextSlotStart, SLOT_MINUTES, summarizeHours, weekdayIndex, zonedInstant, zonedParts } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import TimeSelect from '@/adapters/in/ui/components/TimeSelect'
import { Button, Card, Field, Input, Muted, Select } from '@/adapters/in/ui/kit'
import { EDIT_SCOPE_LABELS } from '../components/EditScopeDialog'
import ColorPicker from '../components/ColorPicker'
import EmojiPicker from '../components/EmojiPicker'
import RecurrenceFields from '../components/RecurrenceFields'
import SeriesPreviewPanel from '../components/SeriesPreviewPanel'
import { useAgenda } from '../hooks/useAgenda'
import { useRecurrenceDraft } from '../hooks/useRecurrenceDraft'

const CONFLICT_REASONS: Record<string, string> = {
  SLOT_UNAVAILABLE: 'la sala ya está reservada',
  OUTSIDE_OPENING_HOURS: 'fuera del horario del sitio',
  LOCATION_CLOSED: 'el lugar está cerrado',
  START_IN_PAST: 'ya ha pasado',
  ALREADY_STARTED: 'ya ha empezado',
  TOO_SHORT: 'dura menos del mínimo de la sala',
  SPACE_INACTIVE: 'la sala no admite reservas',
  NOT_CONFIRMED: 'la reserva está cancelada',
}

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
  /** Solo al modificar: la reserva forma parte de una serie. Entonces `scope` (elegido antes en el diálogo) es obligatorio. */
  recurring?: boolean
  scope?: EditScope
}

/** Formulario de reserva dentro de un lugar: sala, día y tramo en pasos de 30 minutos, dentro del horario. */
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
  const {
    createBooking,
    createRecurringBooking,
    updateBooking,
    updateBookingSeries,
    previewRecurringBooking,
    previewBookingSeriesUpdate,
    getBookingSeriesPattern,
  } = useUseCases()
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
    // Una reserva hecha con una granularidad anterior (p. ej. 10:15) se abre tal cual: solo se ajusta si se mueve.
    if (editing && draft.date === date && draft.start && draft.end && !(isOnSlotGrid(draft.start) && isOnSlotGrid(draft.end))) {
      return { date, start: draft.start, end: draft.end }
    }
    return { date, ...normalizeRange(location, space, date, today, now, draft.start ?? '', draft.end ?? '') }
  })
  const [date, setDate] = useState(initial.date)
  const [start, setStart] = useState(initial.start)
  const [end, setEnd] = useState(initial.end)
  const [reason, setReason] = useState(draft.reason ?? '')
  const [color, setColor] = useState<BookingColor | null>(draft.color ?? null)
  const [emoji, setEmoji] = useState<string | null>(draft.emoji ?? null)
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)
  const [reloadAgenda, setReloadAgenda] = useState(0)
  const [preview, setPreview] = useState<SeriesPreview | null>(null)
  const recurrence = useRecurrenceDraft(date)
  // Con «esta y las siguientes» se puede cambiar el patrón de la serie; parte del vigente (deducido en el servidor).
  const canChangePattern = editing && !!draft.recurring && draft.scope === 'THIS_AND_FOLLOWING'
  const bookingId = draft.bookingId
  useEffect(() => {
    if (!canChangePattern || bookingId === undefined) return
    let current = true
    getBookingSeriesPattern
      .execute(bookingId)
      .then((p) => current && p && recurrence.load(p))
      .catch(() => undefined) // sin patrón deducible se parte de los valores por defecto
    return () => {
      current = false
    }
  }, [canChangePattern, bookingId, getBookingSeriesPattern])
  // Cualquier cambio en el formulario invalida la revisión mostrada.
  const inputsKey = JSON.stringify([spaceId, date, start, end, reason, color, emoji, recurrence.repeat, recurrence.pattern])
  useEffect(() => setPreview(null), [inputsKey])
  const agenda = useAgenda(space?.id, date, location.timezone, reloadAgenda)
  // Al modificar, el hueco de la propia reserva no cuenta como ocupado.
  const ownStart = editing && draft.date && draft.start ? zonedInstant(draft.date, draft.start, location.timezone).getTime() : null
  const busySlots = agenda.filter((b) => new Date(b.start).getTime() !== ownStart)

  const starts = startOptions(location, space, date, today, now)
  const ends = start ? endOptions(location, space, date, start) : []
  // Las horas antiguas fuera de la rejilla de la propia reserva se ofrecen para poder conservarlas.
  const legacy = (list: string[], value: string, original: string) =>
    editing && value !== '' && value === original && !list.includes(value) ? [...list, value].sort() : list
  const startChoices = legacy(starts, start, initial.start)
  const endChoices = legacy(ends, end, initial.end)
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

  function currentCommand() {
    const from = zonedInstant(date, start, location.timezone)
    const to = zonedInstant(date, end, location.timezone)
    return { spaceId: space.id, start: from, end: to, reason, color, emoji }
  }

  /** Cambio de patrón de una serie existente: solo si la persona lo ha pedido. */
  const editedPattern = canChangePattern && recurrence.repeat ? recurrence.pattern : undefined

  function seriesCommand(policy: ConflictPolicy) {
    return {
      ...currentCommand(),
      bookingId: draft.bookingId as number,
      // Nunca se envía un cambio sobre una serie sin alcance explícito.
      scope: draft.scope as EditScope,
      pattern: editedPattern,
      conflictPolicy: policy,
    }
  }

  /** Escribe de verdad. Con `SKIP_CONFLICTS` el servidor omite solo las fechas con conflicto puntual. */
  async function save(policy: ConflictPolicy) {
    let count = 1
    if (draft.bookingId !== undefined) {
      if (draft.recurring) {
        if (!draft.scope) throw new Error('Elige qué reservas de la serie quieres modificar')
        await updateBookingSeries.execute(seriesCommand(policy))
      } else {
        await updateBooking.execute({ ...currentCommand(), bookingId: draft.bookingId })
      }
    } else if (recurrence.repeat) {
      count = (
        await createRecurringBooking.execute({ ...currentCommand(), pattern: recurrence.pattern, conflictPolicy: policy })
      ).length
    } else {
      await createBooking.execute(currentCommand())
    }
    setReloadAgenda((n) => n + 1)
    onBooked(count)
  }

  /** Antes de crear una serie o cambiar su patrón se calcula qué pasaría; si hay algo que revisar, se muestra. */
  async function reviewFirst(): Promise<SeriesPreview | null> {
    let result: SeriesPreview | null = null
    if (draft.bookingId !== undefined && editedPattern && draft.recurring) {
      result = await previewBookingSeriesUpdate.execute(seriesCommand('FAIL'))
    } else if (draft.bookingId === undefined && recurrence.repeat) {
      result = await previewRecurringBooking.execute({ ...currentCommand(), pattern: recurrence.pattern })
    }
    return result && needsReview(result) ? result : null
  }

  async function run(action: () => Promise<void>) {
    setError(null)
    setBusy(true)
    try {
      await action()
    } catch (err) {
      // Un conflicto al modificar una serie se explica fecha a fecha (y permite omitir las omitibles).
      if (err instanceof DomainError && err.code === 'SERIES_UPDATE_CONFLICT' && draft.recurring && draft.scope) {
        try {
          setPreview(await previewBookingSeriesUpdate.execute(seriesCommand('FAIL')))
          return
        } catch {
          // si tampoco se puede calcular la vista previa, se enseña el error original
        }
      }
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    void run(async () => {
      const review = await reviewFirst()
      if (review) setPreview(review)
      else await save('FAIL')
    })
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
            <TimeSelect value={start} options={startChoices} onChange={changeStart} />
          </Field>
          <Field label="Hasta">
            <TimeSelect value={end} options={endChoices} onChange={setEnd} />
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
        {editing && draft.recurring && draft.scope && (
          <p className="rounded-xl bg-brand-50 px-3 py-2 text-sm text-brand-900" data-testid="edit-scope">
            <span className="font-semibold">Se modificará: {EDIT_SCOPE_LABELS[draft.scope]}.</span>{' '}
            {draft.scope !== 'THIS_OCCURRENCE' &&
              'Solo cambian los campos que edites. Las reservas que ya han empezado (pasadas o en curso) no se modifican nunca.'}
          </p>
        )}
        {(!editing || canChangePattern) && <RecurrenceFields draft={recurrence} editing={editing} />}
        <Muted>
          Duración mínima: {space.minBookingMinutes} minutos. Las horas van de {SLOT_MINUTES} en {SLOT_MINUTES} minutos y dentro del
          horario del sitio.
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
        {preview && (
          <SeriesPreviewPanel
            preview={preview}
            timeZone={location.timezone}
            busy={busy}
            onBack={() => setPreview(null)}
            onConfirm={() => void run(() => save('FAIL'))}
            onConfirmSkipping={() => void run(() => save('SKIP_CONFLICTS'))}
          />
        )}
        <ErrorMessage error={error} />
        {error instanceof DomainError && error.conflicts && error.conflicts.length > 0 && (
          <ul className="grid gap-1 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">
            {error.conflicts.map((c) => (
              <li key={c.bookingId}>
                {formatDate(zonedParts(new Date(c.start), location.timezone).date, {
                  weekday: 'short',
                  day: 'numeric',
                  month: 'short',
                })}{' '}
                {zonedParts(new Date(c.start), location.timezone).time}: {CONFLICT_REASONS[c.code] ?? c.code}
              </li>
            ))}
          </ul>
        )}
        <div className="flex flex-wrap gap-2">
          <Button type="submit" loading={busy} disabled={
              !start ||
              !end ||
              ((!editing || !!editedPattern) && recurrence.repeat && recurrence.problem !== null) ||
              (editing && !!draft.recurring && !draft.scope)
            }>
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
