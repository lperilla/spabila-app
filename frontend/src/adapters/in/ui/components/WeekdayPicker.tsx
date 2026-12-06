import { DAYS, type Day } from '@/domain/shared/time'

const LETTER: Record<Day, string> = { MONDAY: 'L', TUESDAY: 'M', WEDNESDAY: 'X', THURSDAY: 'J', FRIDAY: 'V', SATURDAY: 'S', SUNDAY: 'D' }

/** Botones redondos L M X J V S D, los mismos que usan las reservas recurrentes. Solo presentación. */
export default function WeekdayPicker({
  legend,
  days,
  onToggle,
}: {
  legend: string
  days: readonly Day[]
  onToggle: (day: Day) => void
}) {
  return (
    <fieldset className="grid gap-2">
      <legend className="mb-1 text-sm font-medium text-slate-700">{legend}</legend>
      <div className="flex flex-wrap gap-2">
        {DAYS.map(({ day, long }) => {
          const on = days.includes(day)
          return (
            <button
              key={day}
              type="button"
              aria-pressed={on}
              aria-label={long.toLowerCase()}
              title={long.toLowerCase()}
              onClick={() => onToggle(day)}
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
  )
}
