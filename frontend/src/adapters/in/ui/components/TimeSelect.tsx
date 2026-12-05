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

/** Todas las horas del día de 15 en 15 minutos (00:00, 00:15… 23:45). */
const QUARTERS = Array.from({ length: 96 }, (_, i) => {
  const h = String(Math.floor(i / 4)).padStart(2, '0')
  const m = String((i % 4) * 15).padStart(2, '0')
  return `${h}:${m}`
})

/** Selector de hora en pasos de 15 minutos, como el de Teams. Va dentro de un <label>. */
export default function TimeSelect({ value, onChange, min, max, required = true, options: allowed }: TimeSelectProps) {
  const options = allowed ? [...allowed] : QUARTERS.filter((t) => (!min || t >= min) && (!max || t <= max))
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
