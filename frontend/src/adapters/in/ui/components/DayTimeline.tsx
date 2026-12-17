import type { MouseEvent } from 'react'
import { Plus } from 'lucide-react'
import type { ClosureRange } from '@/domain/booking/availability'
import type { CalendarEntry } from '@/domain/booking/model'
import { hhmm, SLOT_MINUTES } from '@/domain/shared/time'
import CalendarEvent, { eventClass } from './CalendarEvent'

/** Ancho en píxeles de una hora en la línea de tiempo del día. */
export const HOUR_WIDTH = 72

export interface TimelineSpace {
  id: number
  name: string
  color: number
}

export interface TimelineEntry {
  entry: CalendarEntry
  startMin: number
  endMin: number
}

interface Props {
  label: string
  spaces: TimelineSpace[]
  entries: TimelineEntry[]
  /** Rango visible en minutos desde las 00:00. */
  gridStart: number
  gridEnd: number
  /** Tramos [inicio, fin) cerrados, en minutos. */
  closed: [number, number][]
  /** Cierres puntuales del lugar ese día (festivos, obras), con su motivo. */
  closures: readonly ClosureRange[]
  /** Minutos hasta los que el día ya pasó (dentro del rango visible). */
  pastUntil: number
  canBook: boolean
  isSelected: (entry: CalendarEntry) => boolean
  onSlot: (spaceId: number, minute: number) => void
  onSelect: (entry: CalendarEntry) => void
}

const px = (min: number, from: number) => ((min - from) / 60) * HOUR_WIDTH

/** Vista del día: una fila por sala y las horas en horizontal, como la agenda de Teams. Solo presentación. */
export default function DayTimeline({
  label,
  spaces,
  entries,
  gridStart,
  gridEnd,
  closed,
  closures,
  pastUntil,
  canBook,
  isSelected,
  onSlot,
  onSelect,
}: Props) {
  const hours = (gridEnd - gridStart) / 60
  const width = hours * HOUR_WIDTH

  function onTrackClick(spaceId: number, e: MouseEvent<HTMLDivElement>) {
    if (!canBook) return
    const x = e.clientX - e.currentTarget.getBoundingClientRect().left
    const minute = gridStart + Math.floor(((x / HOUR_WIDTH) * 60) / SLOT_MINUTES) * SLOT_MINUTES
    onSlot(spaceId, Math.min(Math.max(minute, 0), 23 * 60 + 30))
  }

  return (
    <div
      className="tl overflow-x-auto rounded-2xl border border-slate-200/80 bg-white shadow-sm shadow-slate-900/5"
      role="region"
      aria-label={label}
      tabIndex={0}
    >
      <div style={{ width: `calc(9rem + ${width}px)`, ['--hourw' as string]: `${HOUR_WIDTH}px` }}>
        <div className="tl-row flex border-b border-slate-200 bg-slate-50 text-xs text-slate-500">
          <div className="sticky left-0 z-10 w-36 shrink-0 bg-slate-50 px-3 py-2.5 text-sm font-medium text-slate-600">
            Sala
          </div>
          <div className="relative h-9 shrink-0" style={{ width }} aria-hidden="true">
            {Array.from({ length: hours }, (_, i) => (
              <span key={i} className="absolute top-2.5 -translate-x-1/2 first:translate-x-1" style={{ left: i * HOUR_WIDTH }}>
                {hhmm(gridStart + i * 60).slice(0, 2)}
              </span>
            ))}
          </div>
        </div>
        {spaces.length === 0 && <p className="p-4 text-sm text-slate-500">Este sitio no tiene salas.</p>}
        {spaces.map((space) => {
          const own = entries.filter((e) => e.entry.spaceId === space.id)
          return (
            <div key={space.id} className="tl-row flex border-b border-slate-200 last:border-b-0">
              <div className="sticky left-0 z-10 flex w-36 shrink-0 flex-col justify-center gap-1 border-r border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-900">
                <span className="break-words">{space.name}</span>
                {canBook && (
                  <button
                    type="button"
                    aria-label={`Reservar ${space.name}`}
                    className="inline-flex min-h-8 w-fit items-center gap-1 rounded-lg px-1.5 text-xs font-medium text-brand-700 hover:bg-brand-50"
                    onClick={() => onSlot(space.id, Math.max(gridStart, pastUntil))}
                  >
                    <Plus className="size-3.5" aria-hidden="true" />
                    Reservar
                  </button>
                )}
              </div>
              <div
                className="tl-track relative min-h-20 shrink-0"
                style={{ width, cursor: canBook ? 'pointer' : 'default' }}
                onClick={(e) => onTrackClick(space.id, e)}
              >
                {pastUntil > gridStart && (
                  <div className="tl-past" style={{ left: 0, width: px(pastUntil, gridStart) }} />
                )}
                {closed.map(([a, b]) => (
                  <div key={a} className="tl-closed" style={{ left: px(a, gridStart), width: px(b, a) }} />
                ))}
                {closures.map((c) => (
                  <div
                    key={`${c.start}-${c.end}`}
                    className="tl-closure"
                    title={c.reason ? `Cierre: ${c.reason}` : 'Cierre'}
                    style={{ left: px(Math.max(c.start, gridStart), gridStart), width: px(Math.min(c.end, gridEnd), Math.max(c.start, gridStart)) }}
                  >
                    {c.reason && <span>{c.reason}</span>}
                  </div>
                ))}
                {own.map((p) => (
                  <CalendarEvent
                    key={p.entry.start}
                    detail={{
                      emoji: p.entry.emoji,
                      time: `${hhmm(p.startMin)}–${hhmm(p.endMin)}`,
                      bookedBy: p.entry.bookedBy,
                      reason: p.entry.reason,
                      room: space.name,
                    }}
                    showRoom={false}
                    className={eventClass(space.color, p.entry.color, p.entry.manageable)}
                    selected={isSelected(p.entry)}
                    style={{
                      top: 6,
                      bottom: 6,
                      left: px(p.startMin, gridStart),
                      width: Math.max(px(p.endMin, p.startMin), 24),
                    }}
                    onClick={(e) => {
                      e.stopPropagation()
                      onSelect(p.entry)
                    }}
                  />
                ))}
              </div>
            </div>
          )
        })}
      </div>
    </div>
  )
}
