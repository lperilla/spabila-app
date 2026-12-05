import { X } from 'lucide-react'
import { hasActiveFilters, type MyBookingsFilter } from '@/domain/booking/myBookingsFilter'
import { Button, Field, Input, Select } from '@/adapters/in/ui/kit'

export interface SpaceOption {
  readonly id: number
  readonly name: string
}

export interface SpaceGroup {
  readonly locationName: string
  readonly spaces: readonly SpaceOption[]
}

/** Filtros de «Mis reservas»: sala, fechas, serie y texto. Solo presentación: el estado lo gestiona la pantalla. */
export default function BookingsFilters({
  filter,
  text,
  groups,
  onChange,
  onText,
  onClear,
}: {
  filter: MyBookingsFilter
  /** Texto de búsqueda tal como se escribe (el filtro lo recibe con retraso). */
  text: string
  groups: readonly SpaceGroup[]
  onChange: (change: Partial<MyBookingsFilter>) => void
  onText: (text: string) => void
  onClear: () => void
}) {
  const grouped = groups.length > 1
  return (
    <form
      role="search"
      aria-label="Filtrar reservas"
      className="grid gap-3 sm:grid-cols-2 lg:grid-cols-6"
      onSubmit={(e) => e.preventDefault()}
    >
      <Field label="Sala" className="lg:col-span-2">
        <Select
          value={filter.spaceId ?? ''}
          onChange={(e) => onChange({ spaceId: e.target.value === '' ? null : Number(e.target.value) })}
        >
          <option value="">Todas las salas</option>
          {groups.map((g) =>
            grouped ? (
              <optgroup key={g.locationName} label={g.locationName}>
                {g.spaces.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </optgroup>
            ) : (
              g.spaces.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))
            ),
          )}
        </Select>
      </Field>
      <Field label="Desde">
        <Input type="date" value={filter.fromDate} max={filter.toDate || undefined} onChange={(e) => onChange({ fromDate: e.target.value })} />
      </Field>
      <Field label="Hasta">
        <Input type="date" value={filter.toDate} min={filter.fromDate || undefined} onChange={(e) => onChange({ toDate: e.target.value })} />
      </Field>
      <Field label="Tipo">
        <Select value={filter.recurring} onChange={(e) => onChange({ recurring: e.target.value as MyBookingsFilter['recurring'] })}>
          <option value="all">Todas</option>
          <option value="series">Solo series</option>
          <option value="single">Solo sueltas</option>
        </Select>
      </Field>
      <Field label="Motivo" className="sm:col-span-2 lg:col-span-5">
        <Input type="search" value={text} maxLength={100} placeholder="Buscar en el motivo" onChange={(e) => onText(e.target.value)} />
      </Field>
      <div className="flex items-end">
        <Button
          variant="ghost"
          className="w-full"
          disabled={!hasActiveFilters({ ...filter, text })}
          onClick={onClear}
          icon={<X className="size-4" aria-hidden="true" />}
        >
          Limpiar filtros
        </Button>
      </div>
    </form>
  )
}
