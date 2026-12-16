import { Check } from 'lucide-react'
import { BOOKING_COLORS, type BookingColor } from '@/domain/booking/bookingColor'

export const COLOR_LABELS: Record<BookingColor, string> = {
  rose: 'Rosa',
  orange: 'Naranja',
  amber: 'Ámbar',
  lime: 'Lima',
  emerald: 'Esmeralda',
  teal: 'Turquesa',
  sky: 'Cielo',
  indigo: 'Índigo',
  violet: 'Violeta',
  slate: 'Gris',
}

/**
 * Paleta de colores de una reserva. Es un grupo de botones de radio (flechas para moverse, un solo punto de tabulación)
 * con objetivos táctiles de 44 px; el elegido se marca con un tic, no solo con el color. «Sin color» restablece el
 * estilo predeterminado. Solo presentación.
 */
export default function ColorPicker({
  value,
  onChange,
  label = 'Color de la reserva',
}: {
  value: BookingColor | null
  onChange: (color: BookingColor | null) => void
  label?: string
}) {
  return (
    <fieldset className="grid gap-1.5">
      <legend className="text-sm font-semibold text-slate-700">{label}</legend>
      <div role="radiogroup" aria-label={label} className="flex flex-wrap gap-2">
        <button
          type="button"
          role="radio"
          aria-checked={value === null}
          onClick={() => onChange(null)}
          className={`grid min-h-11 place-items-center rounded-xl border px-3 text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600 ${
            value === null ? 'border-brand-600 bg-brand-50 text-brand-900 ring-2 ring-brand-600/30' : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
          }`}
        >
          Sin color
        </button>
        {BOOKING_COLORS.map((color) => (
          <button
            key={color}
            type="button"
            role="radio"
            aria-checked={value === color}
            aria-label={COLOR_LABELS[color]}
            title={COLOR_LABELS[color]}
            onClick={() => onChange(color)}
            className={`bc-swatch bc-${color} grid size-11 place-items-center rounded-full border-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600 ${
              value === color ? 'ring-2 ring-offset-2 ring-slate-900' : ''
            }`}
          >
            {value === color && <Check className="size-5 text-slate-900" aria-hidden="true" />}
          </button>
        ))}
      </div>
    </fieldset>
  )
}
