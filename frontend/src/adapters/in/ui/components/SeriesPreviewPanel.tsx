import { CalendarCheck, CalendarMinus, CalendarPlus, CircleAlert } from 'lucide-react'
import type { PreviewState, SeriesPreview } from '@/domain/booking/model'
import { formatDate, zonedParts } from '@/domain/shared/time'
import { Button } from '../kit'

const STATES: Record<PreviewState, { label: string; Icon: typeof CalendarCheck; tone: string }> = {
  KEEP: { label: 'Se mantiene', Icon: CalendarCheck, tone: 'text-slate-700' },
  CREATE: { label: 'Se crea', Icon: CalendarPlus, tone: 'text-emerald-800' },
  CANCEL: { label: 'Se cancela', Icon: CalendarMinus, tone: 'text-red-800' },
  CONFLICT: { label: 'Conflicto', Icon: CircleAlert, tone: 'text-amber-900' },
}

const REASONS: Record<string, string> = {
  SLOT_UNAVAILABLE: 'la sala ya está reservada',
  LOCATION_CLOSED: 'el lugar está cerrado',
  OUTSIDE_OPENING_HOURS: 'fuera del horario del sitio',
  START_IN_PAST: 'ya ha pasado',
  ALREADY_STARTED: 'ya ha empezado',
  TOO_SHORT: 'dura menos del mínimo de la sala',
  SPACE_INACTIVE: 'la sala no admite reservas',
  LOCATION_INACTIVE: 'el lugar no admite reservas',
  NOT_CONFIRMED: 'la reserva está cancelada',
}

/**
 * Revisión de un cambio en una serie antes de guardarlo: una línea por fecha (con texto e icono, no solo color) y las
 * opciones que hay: volver al formulario, guardar omitiendo las fechas en conflicto (solo si todas se pueden omitir) o
 * confirmar. Solo presentación: las decisiones las toma el servidor.
 */
export default function SeriesPreviewPanel({
  preview,
  timeZone,
  busy,
  onBack,
  onConfirm,
  onConfirmSkipping,
}: {
  preview: SeriesPreview
  timeZone: string
  busy: boolean
  onBack: () => void
  onConfirm: () => void
  onConfirmSkipping: () => void
}) {
  const conflicts = preview.items.filter((i) => i.state === 'CONFLICT')
  return (
    <section aria-labelledby="series-preview-title" className="grid gap-3 rounded-xl border border-slate-200 p-3">
      <h3 id="series-preview-title" className="font-semibold text-slate-900">
        Revisa los cambios antes de guardar
      </h3>
      {preview.hasBlockingConflicts ? (
        <p role="alert" className="text-sm font-medium text-red-800">
          Hay fechas que no se pueden omitir. Cambia la hora, la sala o los días y vuelve a revisar.
        </p>
      ) : (
        conflicts.length > 0 && (
          <p role="alert" className="text-sm font-medium text-amber-900">
            {conflicts.length === 1 ? 'Una fecha no está disponible.' : `${conflicts.length} fechas no están disponibles.`}{' '}
            Puedes guardar omitiéndolas: no se crearán y las reservas que ya existían en esas fechas no se tocarán.
          </p>
        )
      )}
      <ul className="grid max-h-72 gap-1 overflow-y-auto pr-1" aria-label="Fechas de la serie">
        {preview.items.map((item, i) => {
          const { label, Icon, tone } = STATES[item.state]
          const parts = zonedParts(new Date(item.start), timeZone)
          return (
            <li key={`${item.start}-${i}`} className={`flex min-h-9 items-start gap-2 text-sm ${tone}`}>
              <Icon className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
              <span>
                <span className="font-medium">
                  {formatDate(parts.date, { weekday: 'short', day: 'numeric', month: 'short' })} {parts.time}
                </span>
                {' · '}
                {label}
                {item.state === 'CONFLICT' && `: ${(item.code && REASONS[item.code]) ?? item.code}${item.skippable ? ' (se puede omitir)' : ''}`}
              </span>
            </li>
          )
        })}
      </ul>
      <div className="flex flex-wrap gap-2">
        {!preview.hasConflicts && (
          <Button onClick={onConfirm} loading={busy}>
            Confirmar cambios
          </Button>
        )}
        {preview.hasConflicts && !preview.hasBlockingConflicts && (
          <Button onClick={onConfirmSkipping} loading={busy}>
            Guardar omitiendo {conflicts.length === 1 ? 'esa fecha' : `${conflicts.length} fechas`}
          </Button>
        )}
        <Button variant="secondary" onClick={onBack} disabled={busy}>
          Volver al formulario
        </Button>
      </div>
    </section>
  )
}
