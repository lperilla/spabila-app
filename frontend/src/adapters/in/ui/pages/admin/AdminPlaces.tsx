import { FormEvent, useState } from 'react'
import { SLOT_MINUTES } from '@/domain/shared/time'
import type { ManagedLocation } from '@/domain/location/model'
import type { ManagedSpace } from '@/domain/space/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useAdminPlaces } from '../../hooks/useAdminPlaces'
import { CalendarOff, ChevronDown, ChevronRight, Clock, Pencil, Plus } from 'lucide-react'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import { Badge, Button, Card, EmptyState, Field, Input, Loading, Muted, Panel } from '@/adapters/in/ui/kit'
import ClosuresEditor from './ClosuresEditor'
import HoursEditor from './HoursEditor'

export default function AdminPlaces() {
  const { createLocation } = useUseCases()
  const { locations, spaces, error, reload: load } = useAdminPlaces()
  const [creating, setCreating] = useState(false)

  return (
    <section aria-label="Lugares y espacios" className="grid gap-4">
      <ErrorMessage error={error} />
      {locations === null && !error && <Loading rows={2} />}
      {locations?.length === 0 && <EmptyState title="Todavía no hay lugares." />}
      {locations?.map((location) => (
        <LocationCard
          key={location.id}
          location={location}
          spaces={spaces.filter((s) => s.locationId === location.id)}
          onChanged={load}
        />
      ))}
      {creating ? (
        <Panel>
          <h3 className="font-semibold text-slate-900">Nuevo lugar</h3>
          <LocationForm
            onCancel={() => setCreating(false)}
            onSubmit={async (input) => {
              await createLocation.execute(input)
              setCreating(false)
              load()
            }}
          />
        </Panel>
      ) : (
        <div>
          <Button onClick={() => setCreating(true)} icon={<Plus className="size-4" aria-hidden="true" />}>
            Nuevo lugar
          </Button>
        </div>
      )}
    </section>
  )
}

type PanelName = 'edit' | 'hours' | 'closures' | null

function LocationCard({
  location,
  spaces,
  onChanged,
}: {
  location: ManagedLocation
  spaces: readonly ManagedSpace[]
  onChanged: () => void
}) {
  const { activateLocation, deactivateLocation, updateLocation, createSpace } = useUseCases()
  const [panel, setPanel] = useState<PanelName>(null)
  const [adding, setAdding] = useState(false)
  // Los espacios van ocultos de primeras: con muchos lugares la pantalla sería larguísima.
  const [showSpaces, setShowSpaces] = useState(false)
  const [error, setError] = useState<unknown>(null)

  const toggle = (p: Exclude<PanelName, null>) => setPanel((current) => (current === p ? null : p))

  async function toggleActive() {
    setError(null)
    try {
      await (location.active ? deactivateLocation : activateLocation).execute(location.id)
      onChanged()
    } catch (err) {
      setError(err)
    }
  }

  return (
    <Card as="article" className="grid gap-4">
      <header className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="flex flex-wrap items-center gap-2 text-xl font-semibold text-slate-900">
            {location.name} {!location.active && <Badge tone="warn">Inactivo</Badge>}
          </h2>
          <Muted>{location.timezone}</Muted>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button
            variant="secondary"
            onClick={() => toggle('edit')}
            aria-expanded={panel === 'edit'}
            icon={<Pencil className="size-4" aria-hidden="true" />}
          >
            Editar
          </Button>
          <Button
            variant="secondary"
            onClick={() => toggle('hours')}
            aria-expanded={panel === 'hours'}
            icon={<Clock className="size-4" aria-hidden="true" />}
          >
            Horario
          </Button>
          <Button
            variant="secondary"
            onClick={() => toggle('closures')}
            aria-expanded={panel === 'closures'}
            icon={<CalendarOff className="size-4" aria-hidden="true" />}
          >
            Cierres
          </Button>
          <Button variant={location.active ? 'danger' : 'secondary'} onClick={toggleActive}>
            {location.active ? 'Desactivar' : 'Activar'}
          </Button>
        </div>
      </header>
      <ErrorMessage error={error} />
      {panel === 'edit' && (
        <Panel>
          <LocationForm
            initial={location}
            onCancel={() => setPanel(null)}
            onSubmit={async (input) => {
              await updateLocation.execute({ locationId: location.id, ...input })
              setPanel(null)
              onChanged()
            }}
          />
        </Panel>
      )}
      {panel === 'hours' && <HoursEditor locationId={location.id} />}
      {panel === 'closures' && <ClosuresEditor locationId={location.id} timezone={location.timezone} />}

      <div>
        <Button
          variant="secondary"
          onClick={() => setShowSpaces((v) => !v)}
          aria-expanded={showSpaces}
          aria-controls={`spaces-${location.id}`}
          icon={
            showSpaces ? (
              <ChevronDown className="size-4" aria-hidden="true" />
            ) : (
              <ChevronRight className="size-4" aria-hidden="true" />
            )
          }
        >
          {showSpaces ? 'Ocultar espacios' : 'Mostrar espacios'} ({spaces.length})
        </Button>
      </div>
      {showSpaces && (
        <div id={`spaces-${location.id}`} className="grid gap-4">
          <h3 className="text-base font-semibold text-slate-900">Espacios</h3>
          <ul className="grid divide-y divide-slate-200/80 rounded-xl border border-slate-200/80">
            {spaces.length === 0 && <li className="p-4 text-sm text-slate-500">Este lugar no tiene espacios.</li>}
            {spaces.map((space) => (
              <SpaceRow key={space.id} space={space} onChanged={onChanged} />
            ))}
          </ul>
          {adding ? (
            <Panel>
              <SpaceForm
                locationId={location.id}
                onCancel={() => setAdding(false)}
                onSubmit={async (input) => {
                  await createSpace.execute(input)
                  setAdding(false)
                  onChanged()
                }}
              />
            </Panel>
          ) : (
            <div>
              <Button variant="secondary" onClick={() => setAdding(true)} icon={<Plus className="size-4" aria-hidden="true" />}>
                Añadir espacio
              </Button>
            </div>
          )}
        </div>
      )}
    </Card>
  )
}

function SpaceRow({ space, onChanged }: { space: ManagedSpace; onChanged: () => void }) {
  const { activateSpace, deactivateSpace, updateSpace } = useUseCases()
  const [editing, setEditing] = useState(false)
  const [error, setError] = useState<unknown>(null)

  async function toggleActive() {
    setError(null)
    try {
      await (space.active ? deactivateSpace : activateSpace).execute(space.id)
      onChanged()
    } catch (err) {
      setError(err)
    }
  }

  return (
    <li className="grid gap-3 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <strong className="text-slate-900">{space.name}</strong>{' '}
          {!space.active && <Badge tone="warn">Inactivo</Badge>}
          <div className="text-sm text-slate-500">
            Aforo {space.capacity} · mínimo {space.minBookingMinutes} min
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button
            variant="secondary"
            onClick={() => setEditing((e) => !e)}
            aria-expanded={editing}
            icon={<Pencil className="size-4" aria-hidden="true" />}
          >
            Editar
          </Button>
          <Button variant={space.active ? 'danger' : 'secondary'} onClick={toggleActive}>
            {space.active ? 'Desactivar' : 'Activar'}
          </Button>
        </div>
      </div>
      <ErrorMessage error={error} />
      {editing && (
        <Panel>
          <SpaceForm
            locationId={space.locationId}
            initial={space}
            onCancel={() => setEditing(false)}
            onSubmit={async (input) => {
              await updateSpace.execute({ spaceId: space.id, ...input })
              setEditing(false)
              onChanged()
            }}
          />
        </Panel>
      )}
    </li>
  )
}

function LocationForm({
  initial,
  onSubmit,
  onCancel,
}: {
  initial?: ManagedLocation
  onSubmit: (input: { name: string; description: string; address: string; timezone: string }) => Promise<void>
  onCancel: () => void
}) {
  const [name, setName] = useState(initial?.name ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [address, setAddress] = useState(initial?.address ?? '')
  const [timezone, setTimezone] = useState(initial?.timezone ?? 'Europe/Madrid')
  const [error, setError] = useState<unknown>(null)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      await onSubmit({ name, description, address, timezone })
    } catch (err) {
      setError(err)
    }
  }

  return (
    <form onSubmit={submit} className="grid gap-4">
      <Field label="Nombre">
        <Input value={name} onChange={(e) => setName(e.target.value)} required maxLength={150} />
      </Field>
      <Field label="Dirección">
        <Input value={address} onChange={(e) => setAddress(e.target.value)} maxLength={255} />
      </Field>
      <Field label="Descripción">
        <Input value={description} onChange={(e) => setDescription(e.target.value)} maxLength={2000} />
      </Field>
      <Field label="Zona horaria">
        <Input value={timezone} onChange={(e) => setTimezone(e.target.value)} required />
      </Field>
      <ErrorMessage error={error} />
      <div className="flex flex-wrap gap-2">
        <Button type="submit">Guardar</Button>
        <Button variant="secondary" onClick={onCancel}>
          Cancelar
        </Button>
      </div>
    </form>
  )
}

function SpaceForm({
  locationId,
  initial,
  onSubmit,
  onCancel,
}: {
  locationId: number
  initial?: ManagedSpace
  onSubmit: (input: {
    locationId: number
    name: string
    description: string
    capacity: number
    minBookingMinutes: number
  }) => Promise<void>
  onCancel: () => void
}) {
  const [name, setName] = useState(initial?.name ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [capacity, setCapacity] = useState(String(initial?.capacity ?? 10))
  const [minMinutes, setMinMinutes] = useState(String(initial?.minBookingMinutes ?? SLOT_MINUTES))
  const [error, setError] = useState<unknown>(null)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      await onSubmit({
        locationId,
        name,
        description,
        capacity: Number(capacity),
        minBookingMinutes: Number(minMinutes),
      })
    } catch (err) {
      setError(err)
    }
  }

  return (
    <form onSubmit={submit} className="grid gap-4">
      <Field label="Nombre">
        <Input value={name} onChange={(e) => setName(e.target.value)} required maxLength={150} />
      </Field>
      <Field label="Descripción">
        <Input value={description} onChange={(e) => setDescription(e.target.value)} maxLength={2000} />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Aforo">
          <Input type="number" min={1} value={capacity} onChange={(e) => setCapacity(e.target.value)} required />
        </Field>
        <Field label="Duración mínima (min)">
          <Input
            type="number"
            min={SLOT_MINUTES}
            step={SLOT_MINUTES}
            value={minMinutes}
            onChange={(e) => setMinMinutes(e.target.value)}
            required
          />
        </Field>
      </div>
      <ErrorMessage error={error} />
      <div className="flex flex-wrap gap-2">
        <Button type="submit">Guardar</Button>
        <Button variant="secondary" onClick={onCancel}>
          Cancelar
        </Button>
      </div>
    </form>
  )
}
