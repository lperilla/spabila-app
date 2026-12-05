import { CheckCircle2, CircleAlert } from 'lucide-react'
import { DomainError } from '@/domain/shared/errors'

export function ErrorMessage({ error }: { error: unknown }) {
  if (!error) return null
  const text = error instanceof Error ? error.message : 'Error inesperado'
  const ids = error instanceof DomainError ? error.bookingIds : undefined
  return (
    <p
      role="alert"
      className="flex items-start gap-2 rounded-xl border border-red-200 bg-red-50 px-3 py-2.5 text-sm font-medium text-red-800"
    >
      <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <span>
        {text}
        {ids && ids.length > 0 && <> Reservas afectadas: {ids.map((id) => `#${id}`).join(', ')}.</>}
      </span>
    </p>
  )
}

export function OkMessage({ text }: { text: string | null }) {
  return text ? (
    <p
      role="status"
      className="flex items-start gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-3 py-2.5 text-sm font-medium text-emerald-800"
    >
      <CheckCircle2 className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <span>{text}</span>
    </p>
  ) : null
}
