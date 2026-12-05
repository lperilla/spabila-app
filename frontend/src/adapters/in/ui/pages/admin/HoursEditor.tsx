import { Plus, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useOpeningHours } from '../../hooks/useOpeningHours'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import TimeSelect from '@/adapters/in/ui/components/TimeSelect'
import { DAYS, type Day, type Slot } from '@/domain/shared/time'
import { Button, Field, Muted, Panel } from '@/adapters/in/ui/kit'

type Draft = Record<Day, { open: string; close: string }[]>

const emptyDraft = (): Draft => Object.fromEntries(DAYS.map((d) => [d.day, []])) as unknown as Draft

function toDraft(slots: readonly Slot[]): Draft {
  const draft = emptyDraft()
  for (const s of slots) draft[s.day].push({ open: s.open, close: s.close })
  return draft
}

export default function HoursEditor({ locationId }: { locationId: number }) {
  const { replaceOpeningHours } = useUseCases()
  const { slots: loaded, error: loadError } = useOpeningHours(locationId)
  const [draft, setDraft] = useState<Draft | null>(null)
  const [saveError, setError] = useState<unknown>(null)
  const error = saveError ?? loadError
  const [done, setDone] = useState<string | null>(null)

  useEffect(() => {
    if (loaded) setDraft(toDraft(loaded))
  }, [loaded])

  if (!draft) return <ErrorMessage error={error} />

  function update(day: Day, index: number, field: 'open' | 'close', value: string) {
    setDone(null)
    setDraft((d) => d && { ...d, [day]: d[day].map((s, i) => (i === index ? { ...s, [field]: value } : s)) })
  }

  function add(day: Day) {
    setDone(null)
    setDraft((d) => d && { ...d, [day]: [...d[day], { open: '09:00', close: '14:00' }] })
  }

  function remove(day: Day, index: number) {
    setDone(null)
    setDraft((d) => d && { ...d, [day]: d[day].filter((_, i) => i !== index) })
  }

  function copyMondayToAll() {
    setDone(null)
    setDraft((d) => {
      if (!d) return d
      const monday = d.MONDAY
      return Object.fromEntries(DAYS.map((x) => [x.day, monday.map((s) => ({ ...s }))])) as unknown as Draft
    })
  }

  async function save() {
    if (!draft) return
    setError(null)
    setDone(null)
    const slots: Slot[] = DAYS.flatMap(({ day }) => draft[day].map((s) => ({ day, ...s })))
    try {
      setDraft(toDraft(await replaceOpeningHours.execute({ locationId, slots })))
      setDone('Horario guardado')
    } catch (err) {
      setError(err)
    }
  }

  return (
    <Panel>
      <Muted>Un día sin tramos está cerrado. Puedes añadir varios tramos por día.</Muted>
      {DAYS.map(({ day, long }) => (
        <fieldset key={day} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-3">
          <legend className="px-1 text-sm font-semibold text-slate-800">{long}</legend>
          {draft[day].length === 0 && <span className="text-sm text-slate-500">Cerrado</span>}
          {draft[day].map((slot, i) => (
            <div key={i} className="flex flex-wrap items-end gap-2">
              <Field label={<span className="sr-only">{long} apertura</span>} className="w-28">
                <TimeSelect value={slot.open} onChange={(v) => update(day, i, 'open', v)} />
              </Field>
              <span aria-hidden="true" className="pb-3 text-slate-400">
                –
              </span>
              <Field label={<span className="sr-only">{long} cierre</span>} className="w-28">
                <TimeSelect value={slot.close} onChange={(v) => update(day, i, 'close', v)} />
              </Field>
              <Button
                variant="secondary"
                onClick={() => remove(day, i)}
                aria-label={`Quitar tramo del ${long}`}
                icon={<Trash2 className="size-4" aria-hidden="true" />}
              >
                Quitar
              </Button>
            </div>
          ))}
          <div>
            <Button variant="ghost" className="-ml-3" onClick={() => add(day)} icon={<Plus className="size-4" aria-hidden="true" />}>
              Añadir tramo
            </Button>
          </div>
        </fieldset>
      ))}
      <div className="flex flex-wrap gap-2">
        <Button variant="secondary" onClick={copyMondayToAll}>
          Copiar el lunes a todos los días
        </Button>
        <Button onClick={save}>Guardar horario</Button>
      </div>
      <ErrorMessage error={error} />
      <OkMessage text={done} />
    </Panel>
  )
}
