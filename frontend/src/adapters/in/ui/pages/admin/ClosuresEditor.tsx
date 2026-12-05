import { FormEvent, useState } from 'react'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useClosures } from '../../hooks/useClosures'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import TimeSelect from '@/adapters/in/ui/components/TimeSelect'
import { formatInZone, zonedInstant } from '@/domain/shared/time'
import { Button, Field, Input, Muted, Panel } from '@/adapters/in/ui/kit'

export default function ClosuresEditor({ locationId, timezone }: { locationId: number; timezone: string }) {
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
      <Muted>Festivos u obras en los que todo el lugar está cerrado. Horas en {timezone}.</Muted>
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
        <h4 className="font-semibold text-slate-900">Nuevo cierre</h4>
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
