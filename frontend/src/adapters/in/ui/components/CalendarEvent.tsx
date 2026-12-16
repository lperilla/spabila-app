import { useEffect, useLayoutEffect, useRef, useState, type CSSProperties, type MouseEvent, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import type { BookingColor } from '@/domain/booking/bookingColor'

/** Lo que se sabe de una reserva para pintarla; el texto largo se recorta solo visualmente y aquí va completo. */
export interface EventDetail {
  emoji?: string
  /** Horario completo, p. ej. «09:00–10:30». */
  time: string
  bookedBy: string
  reason?: string | null
  /** Nombre de la sala; en la vista del día es la fila y no se repite dentro del evento. */
  room: string
}

export const eventLabel = (d: EventDetail) =>
  [d.room, d.time.replace('–', ' a '), d.bookedBy, d.reason].filter(Boolean).join(', ') + (d.emoji ? `, ${d.emoji}` : '')

/** Clases del evento: tono de la sala (franja lateral), color propio de la reserva (relleno) y «mía». */
export function eventClass(spaceHue: number, color: BookingColor | undefined, manageable: boolean, base = 'cal-event') {
  return `${base} c${spaceHue}${color ? ` bc-${color} styled` : ''}${manageable ? ' mine' : ''}`
}

function Tooltip({ detail, anchor, onEnter, onLeave }: { detail: EventDetail; anchor: HTMLElement; onEnter: () => void; onLeave: () => void }) {
  const ref = useRef<HTMLDivElement>(null)

  // Se coloca junto al evento y se ajusta a la ventana (debajo, o encima si no cabe): no lo corta ningún contenedor.
  useLayoutEffect(() => {
    const tip = ref.current
    if (!tip) return
    const margin = 8
    const rect = anchor.getBoundingClientRect()
    let top = rect.bottom + 2
    if (top + tip.offsetHeight > window.innerHeight - margin) top = Math.max(margin, rect.top - tip.offsetHeight - 2)
    const left = Math.min(Math.max(margin, rect.left), Math.max(margin, window.innerWidth - tip.offsetWidth - margin))
    tip.style.top = `${top}px`
    tip.style.left = `${left}px`
  })

  return createPortal(
    <div
      ref={ref}
      aria-hidden="true"
      className="ev-tooltip"
      onPointerEnter={onEnter}
      onPointerLeave={onLeave}
    >
      <p className="font-semibold">
        {detail.emoji && <span className="mr-1">{detail.emoji}</span>}
        {detail.room}
      </p>
      <p>{detail.time}</p>
      <p>{detail.bookedBy}</p>
      {detail.reason && <p className="ev-tooltip-reason">{detail.reason}</p>}
    </div>,
    document.body,
  )
}

/**
 * Evento del calendario (semana y día). El contenido se adapta al tamaño real del evento con consultas de contenedor
 * (emoji y horario siempre; después reservante, motivo y sala). Escritorio: tooltip con ratón y con foco de teclado
 * (se cierra con Esc y se puede recorrer con el puntero); táctil: la pulsación selecciona y abre el detalle de la
 * pantalla. El nombre accesible lleva siempre la información completa. Solo presentación.
 */
export default function CalendarEvent({
  detail,
  className,
  style,
  selected,
  showRoom,
  onClick,
}: {
  detail: EventDetail
  className: string
  style: CSSProperties
  selected: boolean
  /** En la vista de semana la sala va en la segunda línea; en la del día ya es la fila. */
  showRoom: boolean
  onClick: (e: MouseEvent<HTMLButtonElement>) => void
}): ReactNode {
  const button = useRef<HTMLButtonElement>(null)
  const timer = useRef<number | undefined>(undefined)
  const [open, setOpen] = useState(false)

  const show = () => {
    window.clearTimeout(timer.current)
    setOpen(true)
  }
  const hide = () => {
    window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => setOpen(false), 120)
  }

  useEffect(() => {
    if (!open) return
    const close = () => setOpen(false)
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && close()
    window.addEventListener('keydown', onKey)
    window.addEventListener('scroll', close, true)
    window.addEventListener('resize', close)
    return () => {
      window.removeEventListener('keydown', onKey)
      window.removeEventListener('scroll', close, true)
      window.removeEventListener('resize', close)
    }
  }, [open])

  useEffect(() => () => window.clearTimeout(timer.current), [])

  return (
    <>
      <button
        ref={button}
        type="button"
        className={className}
        style={style}
        aria-pressed={selected}
        aria-label={eventLabel(detail)}
        onClick={onClick}
        onPointerEnter={(e) => e.pointerType === 'mouse' && show()}
        onPointerLeave={(e) => e.pointerType === 'mouse' && hide()}
        onFocus={(e) => e.currentTarget.matches(':focus-visible') && show()}
        onBlur={() => {
          window.clearTimeout(timer.current)
          setOpen(false)
        }}
      >
        <span className="ev-head">
          {detail.emoji && (
            <span className="ev-emoji" aria-hidden="true">
              {detail.emoji}
            </span>
          )}
          <span className="ev-time">{detail.time}</span>
        </span>
        <span className="ev-who">
          {detail.bookedBy}
          {showRoom && <span className="ev-room"> · {detail.room}</span>}
        </span>
        {detail.reason && <span className="ev-reason">{detail.reason}</span>}
      </button>
      {open && button.current && (
        <Tooltip detail={detail} anchor={button.current} onEnter={show} onLeave={hide} />
      )}
    </>
  )
}
