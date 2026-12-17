import { SLOT_MINUTES } from '@/domain/shared/time'
import { Select } from '../kit'

interface TimeSelectProps {
  value: string
  onChange: (value: string) => void
  /** Primera hora que se ofrece (inclusive), "HH:MM". */
  min?: string
  /** Última hora que se ofrece (inclusive), "HH:MM". */
  max?: string
  required?: boolean
  /** Lista cerrada de horas permitidas "HH:MM"; si se da, sustituye a la rejilla completa (y a min/max). */
  options?: string[]
}

/** Todas las horas del día en pasos de `SLOT_MINUTES` (00:00, 00:30… 23:30). */
const SLOTS = Array.from({ length: (24 * 60) / SLOT_MINUTES }, (_, i) => {
  const minutes = i * SLOT_MINUTES
  return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
})

/** Selector de hora en pasos de `SLOT_MINUTES`, como el de Teams. Va dentro de un <label>. */
export default function TimeSelect({ value, onChange, min, max, required = true, options: allowed }: TimeSelectProps) {
  const options = allowed ? [...allowed] : SLOTS.filter((t) => (!min || t >= min) && (!max || t <= max))
  // Un valor que no esté en la rejilla (datos antiguos) no se oculta: se muestra tal cual. Con lista cerrada sí
  // se respeta la lista: el formulario ya corrige el valor para que esté en ella.
  if (!allowed && value && !options.includes(value)) options.push(value)
  options.sort()
  return (
    <Select value={value} onChange={(e) => onChange(e.target.value)} required={required}>
      {!value && <option value="" />}
      {options.map((t) => (
        <option key={t} value={t}>
          {t}
        </option>
      ))}
    </Select>
  )
}
