import { formatDate } from '@/domain/shared/time'
import type { RecurrenceDraft } from '../hooks/useRecurrenceDraft'
import { Field, Input, Muted } from '../kit'
import WeekdayPicker from './WeekdayPicker'


const short = (date: string) => formatDate(date, { weekday: 'short', day: 'numeric', month: 'short' })
const PREVIEW = 6

/** Campos de la serie recurrente (periodicidad, días y final) con una vista previa de las fechas. Solo presentación. */
export default function RecurrenceFields({ draft, editing = false }: { draft: RecurrenceDraft; editing?: boolean }) {
  const { dates, problem } = draft
  return (
    <div className="grid gap-3 rounded-xl border border-slate-200 p-3">
      <label className="flex min-h-11 items-center gap-3 font-medium text-slate-800">
        <input
          type="checkbox"
          className="size-5 accent-brand-600"
          checked={draft.repeat}
          onChange={(e) => draft.setRepeat(e.target.checked)}
        />
        {editing ? 'Cambiar los días y la repetición de esta serie' : 'Repetir'}
      </label>
      {draft.repeat && (
        <>
          <Field label="Repetir cada (semanas)">
            <Input
              type="number"
              inputMode="numeric"
              min={1}
              max={52}
              value={draft.intervalWeeks}
              className="sm:max-w-32"
              onChange={(e) => draft.setIntervalWeeks(Number(e.target.value))}
              required
            />
          </Field>

          <WeekdayPicker legend="Se repite los" days={draft.days} onToggle={draft.toggleDay} />

          <fieldset className="grid gap-2">
            <legend className="mb-1 text-sm font-medium text-slate-700">Termina</legend>
            <label className="flex min-h-11 flex-wrap items-center gap-3 text-slate-800">
              <input
                type="radio"
                name="recurrence-end"
                className="size-5 accent-brand-600"
                checked={draft.endKind === 'count'}
                onChange={() => draft.setEndKind('count')}
              />
              Después de
              <Input
                type="number"
                inputMode="numeric"
                min={2}
                max={52}
                aria-label="Número de reservas (2 a 52)"
                value={draft.occurrences}
                disabled={draft.endKind !== 'count'}
                className="w-24"
                onChange={(e) => draft.setOccurrences(Number(e.target.value))}
              />
              reservas
            </label>
            <label className="flex min-h-11 flex-wrap items-center gap-3 text-slate-800">
              <input
                type="radio"
                name="recurrence-end"
                className="size-5 accent-brand-600"
                checked={draft.endKind === 'until'}
                onChange={() => draft.setEndKind('until')}
              />
              El día
              <Input
                type="date"
                aria-label="Fecha final de la serie"
                value={draft.until}
                disabled={draft.endKind !== 'until'}
                className="w-44"
                onChange={(e) => draft.setUntil(e.target.value)}
              />
            </label>
          </fieldset>

          <div aria-live="polite" className="grid gap-1">
            {problem ? (
              <p className="text-sm font-medium text-amber-800">{problem}</p>
            ) : (
              <>
                <Muted>
                  {editing ? 'La serie quedará con' : 'Se crearán'} {dates.length} reservas, de {short(dates[0])} a{' '}
                  {short(dates[dates.length - 1])}:{' '}
                  {dates.slice(0, PREVIEW).map(short).join(', ')}
                  {dates.length > PREVIEW && '…'}
                </Muted>
                <Muted>
                  Antes de guardar revisarás qué fechas se crean, se mantienen o se cancelan, y si alguna no está libre.
                </Muted>
              </>
            )}
          </div>
        </>
      )}
    </div>
  )
}
