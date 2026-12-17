import { useState } from 'react'
import { hasEnded, isInProgress } from '@/domain/booking/model'
import { zonedInstant, zonedParts } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import CancelBookingDialog from '@/adapters/in/ui/components/CancelBookingDialog'
import TimeSelect from '@/adapters/in/ui/components/TimeSelect'
import { Badge, Button, Field, Muted } from '@/adapters/in/ui/kit'

export type RunAction = (action: () => Promise<unknown>, message: string) => Promise<void>

/** Cancelar (reserva futura) o finalizar / ampliar (reserva en curso). */
export default function BookingActions({
  booking,
  run,
  onEdit,
  inTable = false,
}: {
  booking: { id: number; start: string; end: string; timezone: string; recurring?: boolean }
  run: RunAction
  /** Si se indica, una reserva futura ofrece «Modificar». */
  onEdit?: () => void
  /** En la tabla de «Mis reservas» el estado ya tiene su columna: no se repite y no lleva margen superior. */
  inTable?: boolean
}) {
  const { cancelBooking, cancelBookingSeries, finishBooking, extendBooking } = useUseCases()
  const now = new Date()
  const inProgress = isInProgress(booking, now)
  const endParts = zonedParts(new Date(booking.end), booking.timezone)
  const [newEnd, setNewEnd] = useState(endParts.time)
  const [asking, setAsking] = useState(false)
  const top = inTable ? '' : 'mt-3 '

  // Una reserva que ya terminó no admite acciones (ni ampliar, ni finalizar, ni cancelar).
  if (hasEnded(booking, now)) return inTable ? null : <Muted className="mt-3">Esta reserva ya terminó.</Muted>

  if (!inProgress) {
    return (
      <div className={`${top}flex flex-wrap gap-2`}>
        {onEdit && (
          <Button variant="secondary" onClick={onEdit}>
            Modificar
          </Button>
        )}
        <Button variant="danger" onClick={() => setAsking(true)}>
          Cancelar
        </Button>
        {asking && (
          <CancelBookingDialog
            recurring={!!booking.recurring}
            onCancel={() => setAsking(false)}
            onConfirm={(scope) => {
              setAsking(false)
              if (scope === 'THIS_AND_FOLLOWING') void run(() => cancelBookingSeries.execute(booking.id), 'Reservas canceladas')
              else void run(() => cancelBooking.execute(booking.id), 'Reserva cancelada')
            }}
          />
        )}
      </div>
    )
  }
  return (
    <div className={`${top}flex flex-wrap ${inTable ? 'items-center' : 'items-end'} gap-3`}>
      {!inTable && <Badge tone="accent">En curso</Badge>}
      <Button variant="secondary" onClick={() => run(() => finishBooking.execute(booking.id), 'Reserva finalizada')}>
        Finalizar ahora
      </Button>
      <Field label="Nuevo fin" className={inTable ? 'w-auto grid-flow-col items-center' : 'w-32'}>
        <TimeSelect value={newEnd} min={endParts.time} onChange={setNewEnd} />
      </Field>
      <Button
        onClick={() =>
          run(
            () => extendBooking.execute({ bookingId: booking.id, end: zonedInstant(endParts.date, newEnd, booking.timezone) }),
            'Reserva ampliada',
          )
        }
      >
        Ampliar
      </Button>
    </div>
  )
}
