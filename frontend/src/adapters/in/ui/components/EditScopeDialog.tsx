import { useEffect, useRef, useState } from 'react'
import type { EditScope } from '@/domain/booking/command'
import { Button } from '../kit'

export const EDIT_SCOPE_LABELS: Record<EditScope, string> = {
  THIS_OCCURRENCE: 'Solo esta reserva',
  THIS_AND_FOLLOWING: 'Esta reserva y las siguientes',
  ENTIRE_SERIES: 'Todas las reservas de la serie',
}

const OPTIONS: ReadonlyArray<{ scope: EditScope; description: string }> = [
  { scope: 'THIS_OCCURRENCE', description: 'Los cambios se aplicarán únicamente a esta reserva' },
  { scope: 'THIS_AND_FOLLOWING', description: 'Los cambios se aplicarán a esta reserva y a las posteriores de la serie' },
  { scope: 'ENTIRE_SERIES', description: 'Los cambios se aplicarán a todas las reservas de la serie, excepto las que ya han empezado' },
]

/**
 * Diálogo modal para elegir qué reservas de una serie se modifican. Sin opción preseleccionada y con «Continuar»
 * deshabilitado hasta elegir. Usa `<dialog>` nativo: foco atrapado, Esc cancela. Solo presentación.
 */
export default function EditScopeDialog({
  onConfirm,
  onCancel,
}: {
  onConfirm: (scope: EditScope) => void
  onCancel: () => void
}) {
  const ref = useRef<HTMLDialogElement>(null)
  const [scope, setScope] = useState<EditScope | null>(null)

  useEffect(() => {
    const dialog = ref.current
    if (dialog && !dialog.open) dialog.showModal()
    return () => dialog?.close()
  }, [])

  return (
    <dialog
      ref={ref}
      aria-labelledby="edit-scope-title"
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
        <fieldset className="grid gap-2">
          <legend id="edit-scope-title" className="mb-2 text-lg font-semibold text-slate-900">
            ¿Qué reservas quieres modificar?
          </legend>
          {OPTIONS.map((o) => (
            <label
              key={o.scope}
              className="flex min-h-11 cursor-pointer items-start gap-3 rounded-xl border border-slate-200 p-3 hover:bg-slate-50 has-[:checked]:border-brand-600 has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-brand-600"
            >
              <input
                type="radio"
                name="edit-scope"
                value={o.scope}
                checked={scope === o.scope}
                onChange={() => setScope(o.scope)}
                className="mt-1 size-5 shrink-0 accent-brand-600"
              />
              <span className="grid gap-0.5">
                <span className="font-semibold text-slate-900">{EDIT_SCOPE_LABELS[o.scope]}</span>
                <span className="text-sm text-slate-600">{o.description}</span>
              </span>
            </label>
          ))}
        </fieldset>
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="secondary" onClick={onCancel}>
            Cancelar
          </Button>
          <Button type="submit" disabled={scope === null}>
            Continuar
          </Button>
        </div>
      </form>
    </dialog>
  )
}
