import { formatDate } from '@/domain/shared/time'
import type { RecurrenceDraft } from '../hooks/useRecurrenceDraft'
import { Field, Input, Muted } from '../kit'

const LETTER = { MONDAY: 'L', TUESDAY: 'M', WEDNESDAY: 'X', THURSDAY: 'J', FRIDAY: 'V', SATURDAY: 'S', SUNDAY: 'D' } as const
const LONG = { MONDAY: 'lunes', TUESDAY: 'martes', WEDNESDAY: 'miércoles', THURSDAY: 'jueves', FRIDAY: 'viernes', SATURDAY: 'sábado', SUNDAY: 'domingo' } as const
const ORDER = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'] as const

const short = (date: string) => formatDate(date, { weekday: 'short', day: 'numeric', month: 'short' })
const PREVIEW = 6

/** Campos de la serie recurrente (periodicidad, días y final) con una vista previa de las fechas. Solo presentación. */
export default function RecurrenceFields({ draft }: { draft: RecurrenceDraft }) {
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
        Repetir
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

          <fieldset className="grid gap-2">
            <legend className="mb-1 text-sm font-medium text-slate-700">Se repite los</legend>
            <div className="flex flex-wrap gap-2">
              {ORDER.map((day) => {
                const on = draft.days.includes(day)
                return (
                  <button
                    key={day}
                    type="button"
                    aria-pressed={on}
                    aria-label={LONG[day]}
                    title={LONG[day]}
                    onClick={() => draft.toggleDay(day)}
                    className={`grid size-11 place-items-center rounded-full border text-sm font-semibold transition-colors ${
                      on
                        ? 'border-brand-600 bg-brand-600 text-white'
                        : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-100'
                    }`}
                  >
                    {LETTER[day]}
                  </button>
                )
              })}
            </div>
          </fieldset>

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
                  Se crearán {dates.length} reservas, de {short(dates[0])} a {short(dates[dates.length - 1])}:{' '}
                  {dates.slice(0, PREVIEW).map(short).join(', ')}
                  {dates.length > PREVIEW && '…'}
                </Muted>
                <Muted>
                  Si alguna fecha no está libre o cae fuera del horario, no se crea ninguna.
                </Muted>
              </>
            )}
          </div>
        </>
      )}
    </div>
  )
}
