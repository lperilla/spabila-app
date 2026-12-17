import { useEffect, useRef, useState } from 'react'
import { Button } from '../kit'

export type CancelScope = 'THIS_OCCURRENCE' | 'THIS_AND_FOLLOWING'

const OPTIONS: ReadonlyArray<{ scope: CancelScope; label: string; description: string }> = [
  { scope: 'THIS_OCCURRENCE', label: 'Solo esta', description: 'Se cancela únicamente esta reserva' },
  { scope: 'THIS_AND_FOLLOWING', label: 'Esta y las siguientes', description: 'Se cancelan esta reserva y las posteriores de la serie' },
]

/**
 * Confirmación modal de una cancelación. En una serie pide además el alcance (sin opción preseleccionada).
 * Usa `<dialog>` nativo: foco atrapado, Esc cierra. Solo presentación.
 */
export default function CancelBookingDialog({
  recurring,
  onConfirm,
  onCancel,
}: {
  recurring: boolean
  onConfirm: (scope: CancelScope) => void
  onCancel: () => void
}) {
  const ref = useRef<HTMLDialogElement>(null)
  const [scope, setScope] = useState<CancelScope | null>(recurring ? null : 'THIS_OCCURRENCE')

  useEffect(() => {
    const dialog = ref.current
    if (dialog && !dialog.open) dialog.showModal()
    return () => dialog?.close()
  }, [])

  return (
    <dialog
      ref={ref}
      aria-labelledby="cancel-booking-title"
      onCancel={(e) => {
        e.preventDefault()
        onCancel()
      }}
      className="m-auto w-[calc(100%-2rem)] max-w-md rounded-2xl p-0 shadow-xl backdrop:bg-slate-900/50"
    >
      <form
        method="dialog"
        className="grid gap-4 p-5"
        onSubmit={(e) => {
          e.preventDefault()
          if (scope) onConfirm(scope)
        }}
      >
        {recurring ? (
          <fieldset className="grid gap-2">
            <legend id="cancel-booking-title" className="mb-2 text-lg font-semibold text-slate-900">
              ¿Qué reservas quieres cancelar?
            </legend>
            {OPTIONS.map((o) => (
              <label
                key={o.scope}
                className="flex min-h-11 cursor-pointer items-start gap-3 rounded-xl border border-slate-200 p-3 hover:bg-slate-50 has-[:checked]:border-brand-600 has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-brand-600"
              >
                <input
                  type="radio"
                  name="cancel-scope"
                  value={o.scope}
                  checked={scope === o.scope}
                  onChange={() => setScope(o.scope)}
                  className="mt-1 size-5 shrink-0 accent-brand-600"
                />
                <span className="grid gap-0.5">
                  <span className="font-semibold text-slate-900">{o.label}</span>
                  <span className="text-sm text-slate-600">{o.description}</span>
                </span>
              </label>
            ))}
          </fieldset>
        ) : (
          <div className="grid gap-1">
            <h2 id="cancel-booking-title" className="text-lg font-semibold text-slate-900">
              ¿Cancelar esta reserva?
            </h2>
            <p className="text-sm text-slate-600">La sala quedará libre y no se puede deshacer.</p>
          </div>
        )}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="secondary" onClick={onCancel}>
            Volver
          </Button>
          <Button type="submit" variant="danger" disabled={scope === null}>
            Cancelar reserva
          </Button>
        </div>
      </form>
    </dialog>
  )
}
