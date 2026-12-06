import { FormEvent, useState } from 'react'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useClosures } from '../../hooks/useClosures'
import { useRecurringClosures } from '../../hooks/useRecurringClosures'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import TimeSelect from '@/adapters/in/ui/components/TimeSelect'
import WeekdayPicker from '@/adapters/in/ui/components/WeekdayPicker'
import { formatDate, formatInZone, summarizeDays, zonedInstant, type Day } from '@/domain/shared/time'
import { Button, Field, Input, Muted, Panel } from '@/adapters/in/ui/kit'

/** Cierres del lugar: tramos concretos (festivos, obras) y franjas horarias que se repiten cada semana (comida…). */
export default function ClosuresEditor({ locationId, timezone }: { locationId: number; timezone: string }) {
  return (
    <div className="grid gap-4">
      <OneOffClosures locationId={locationId} timezone={timezone} />
      <RecurringClosures locationId={locationId} timezone={timezone} />
    </div>
  )
}

function OneOffClosures({ locationId, timezone }: { locationId: number; timezone: string }) {
  const { addClosure, removeClosure } = useUseCases()
  const { closures, error: loadError, reload } = useClosures(locationId)
  const [actionError, setError] = useState<unknown>(null)
  const error = actionError ?? loadError
  const [startDate, setStartDate] = useState('')
  const [startTime, setStartTime] = useState('00:00')
  const [endDate, setEndDate] = useState('')
  const [endTime, setEndTime] = useState('23:45')
  const [reason, setReason] = useState('')

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      await addClosure.execute({
        locationId,
        start: zonedInstant(startDate, startTime, timezone),
        end: zonedInstant(endDate, endTime, timezone),
        reason,
      })
      setReason('')
      reload()
    } catch (err) {
      setError(err)
    }
  }

  async function remove(id: number) {
    setError(null)
    try {
      await removeClosure.execute({ locationId, closureId: id })
      reload()
    } catch (err) {
      setError(err)
    }
  }

  return (
    <Panel>
      <h4 className="font-semibold text-slate-900">Cierres puntuales</h4>
      <Muted>Festivos u obras en los que todo el lugar está cerrado, de una fecha y hora a otra. Horas en {timezone}.</Muted>
      <ul className="grid gap-2">
        {closures?.length === 0 && <li className="text-sm text-slate-500">No hay cierres.</li>}
        {closures?.map((c) => (
          <li
            key={c.id}
            className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 bg-white p-3"
          >
            <div className="text-sm text-slate-800">
              {formatInZone(c.start, timezone)} – {formatInZone(c.end, timezone)}
              {c.reason && <div className="text-slate-500">{c.reason}</div>}
            </div>
            <Button variant="secondary" onClick={() => remove(c.id)}>
              Eliminar
            </Button>
          </li>
        ))}
      </ul>
      <form onSubmit={submit} className="grid gap-3 border-t border-slate-200 pt-4">
        <h5 className="font-semibold text-slate-900">Nuevo cierre puntual</h5>
        <div className="grid grid-cols-[1fr_8rem] gap-3">
          <Field label="Desde (fecha)">
            <Input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} required />
          </Field>
          <Field label="Hora">
            <TimeSelect value={startTime} onChange={setStartTime} />
          </Field>
        </div>
        <div className="grid grid-cols-[1fr_8rem] gap-3">
          <Field label="Hasta (fecha)">
            <Input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} required />
          </Field>
          <Field label="Hora">
            <TimeSelect value={endTime} onChange={setEndTime} />
          </Field>
        </div>
        <Field label="Motivo (opcional)">
          <Input value={reason} maxLength={255} onChange={(e) => setReason(e.target.value)} />
        </Field>
        <ErrorMessage error={error} />
        <div>
          <Button type="submit">Añadir cierre</Button>
        </div>
      </form>
    </Panel>
  )
}

const short = (date: string) => formatDate(date, { day: 'numeric', month: 'short', year: 'numeric' })

function RecurringClosures({ locationId, timezone }: { locationId: number; timezone: string }) {
  const { addRecurringClosure, removeRecurringClosure } = useUseCases()
  const { closures, error: loadError, reload } = useRecurringClosures(locationId)
  const [actionError, setError] = useState<unknown>(null)
  const error = actionError ?? loadError
  const [days, setDays] = useState<readonly Day[]>([])
  const [start, setStart] = useState('13:00')
  const [end, setEnd] = useState('15:00')
  const [validFrom, setValidFrom] = useState('')
  const [validUntil, setValidUntil] = useState('')
  const [reason, setReason] = useState('')

  const toggleDay = (day: Day) =>
    setDays((current) => (current.includes(day) ? current.filter((d) => d !== day) : [...current, day]))
  const problem =
    days.length === 0
      ? 'Elige al menos un día de la semana.'
      : end <= start
        ? 'La hora de fin debe ser posterior a la de inicio.'
        : validFrom && validUntil && validUntil < validFrom
          ? 'La fecha final no puede ser anterior a la inicial.'
          : null

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    if (problem) return
    try {
      await addRecurringClosure.execute({ locationId, days, start, end, validFrom, validUntil, reason })
      setDays([])
      setReason('')
      reload()
    } catch (err) {
      setError(err)
    }
  }

  async function remove(id: number) {
    setError(null)
    try {
      await removeRecurringClosure.execute({ locationId, closureId: id })
      reload()
    } catch (err) {
      setError(err)
    }
  }

  return (
    <Panel>
      <h4 className="font-semibold text-slate-900">Cierres semanales por franja horaria</h4>
      <Muted>
        Una franja de horas en la que todo el lugar cierra los días elegidos, como la hora de comida. Horas en {timezone}.
      </Muted>
      <ul className="grid gap-2">
        {closures?.length === 0 && <li className="text-sm text-slate-500">No hay cierres semanales.</li>}
        {closures?.map((c) => (
          <li
            key={c.id}
            className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 bg-white p-3"
          >
            <div className="text-sm text-slate-800">
              {c.start}–{c.end}, {summarizeDays(c.days)}
              {(c.validFrom || c.validUntil) && (
                <span className="text-slate-500">
                  {c.validFrom ? ` desde el ${short(c.validFrom)}` : ''}
                  {c.validUntil ? ` hasta el ${short(c.validUntil)}` : ''}
                </span>
              )}
              {c.reason && <div className="text-slate-500">{c.reason}</div>}
            </div>
            <Button variant="secondary" onClick={() => remove(c.id)}>
              Eliminar
            </Button>
          </li>
        ))}
      </ul>
      <form onSubmit={submit} className="grid gap-3 border-t border-slate-200 pt-4">
        <h5 className="font-semibold text-slate-900">Nuevo cierre semanal</h5>
        <div className="grid grid-cols-2 gap-3 sm:max-w-sm">
          <Field label="Cierra desde las">
            <TimeSelect value={start} onChange={setStart} />
          </Field>
          <Field label="Hasta las">
            <TimeSelect value={end} onChange={setEnd} />
          </Field>
        </div>
        <WeekdayPicker legend="Se repite los" days={days} onToggle={toggleDay} />
        <div className="grid gap-3 sm:grid-cols-2 sm:max-w-md">
          <Field label="Desde el día (opcional)">
            <Input type="date" value={validFrom} onChange={(e) => setValidFrom(e.target.value)} />
          </Field>
          <Field label="Hasta el día (opcional)">
            <Input type="date" value={validUntil} onChange={(e) => setValidUntil(e.target.value)} />
          </Field>
        </div>
        <Field label="Motivo (opcional)">
          <Input value={reason} maxLength={255} placeholder="Hora de comida" onChange={(e) => setReason(e.target.value)} />
        </Field>
        <div aria-live="polite">
          {problem ? (
            <p className="text-sm font-medium text-amber-800">{problem}</p>
          ) : (
            <Muted>
              El lugar cerrará de {start} a {end} los {summarizeDays(days)}.
            </Muted>
          )}
        </div>
        <ErrorMessage error={error} />
        <div>
          <Button type="submit" disabled={problem !== null}>
            Añadir cierre semanal
          </Button>
        </div>
      </form>
    </Panel>
  )
}
