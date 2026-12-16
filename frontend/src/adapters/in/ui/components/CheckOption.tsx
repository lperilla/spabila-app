import type { ReactNode } from 'react'

/** Casilla con título y explicación; toda la fila se puede pulsar (objetivo táctil de 44 px). Solo presentación. */
export default function CheckOption({
  checked,
  onChange,
  title,
  description,
  disabled = false,
}: {
  checked: boolean
  onChange: (checked: boolean) => void
  title: ReactNode
  description?: ReactNode
  disabled?: boolean
}) {
  return (
    <label
      className={`flex min-h-11 items-start gap-3 rounded-xl border border-slate-200 p-3 ${
        disabled ? 'opacity-60' : 'cursor-pointer hover:bg-slate-50'
      }`}
    >
      <input
        type="checkbox"
        className="mt-1 size-5 shrink-0 accent-brand-600"
        checked={checked}
        disabled={disabled}
        onChange={(e) => onChange(e.target.checked)}
      />
      <span className="grid gap-0.5">
        <span className="font-semibold text-slate-900">{title}</span>
        {description && <span className="text-sm text-slate-600">{description}</span>}
      </span>
    </label>
  )
}
