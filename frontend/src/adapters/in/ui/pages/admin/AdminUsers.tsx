import { useState } from 'react'
import { allowedStatusChanges, type ManagedUser, type UserStatus } from '@/domain/user/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useUsers } from '../../hooks/useUsers'
import { ErrorMessage } from '@/adapters/in/ui/components/Message'
import { Badge, Button, type ButtonVariant, EmptyState, Field, Loading, Select } from '@/adapters/in/ui/kit'

const STATUS_LABEL: Record<UserStatus, string> = {
  PENDING: 'Pendientes',
  ACTIVE: 'Activos',
  REJECTED: 'Rechazados',
  BLOCKED: 'Bloqueados',
}

// Texto y estilo del botón de cada transición; qué transiciones existen lo decide el dominio (`allowedStatusChanges`).
const ACTION: Record<UserStatus, { label: string; variant: ButtonVariant }> = {
  ACTIVE: { label: 'Aprobar', variant: 'primary' },
  REJECTED: { label: 'Rechazar', variant: 'danger' },
  BLOCKED: { label: 'Bloquear', variant: 'danger' },
  PENDING: { label: 'Pendiente', variant: 'secondary' },
}

/** El botón que lleva a ACTIVE se llama «Desbloquear» si el usuario estaba bloqueado. */
const actionFor = (from: UserStatus, to: UserStatus) =>
  from === 'BLOCKED' && to === 'ACTIVE' ? { label: 'Desbloquear', variant: 'primary' as ButtonVariant } : ACTION[to]

const initials = (name: string) =>
  name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase())
    .join('')

export default function AdminUsers() {
  const [filter, setFilter] = useState<UserStatus>('PENDING')
  const { changeUserStatus } = useUseCases()
  const { users, error: loadError, reload } = useUsers(filter)
  const [actionError, setError] = useState<unknown>(null)
  const error = actionError ?? loadError

  async function change(user: ManagedUser, to: UserStatus) {
    setError(null)
    try {
      await changeUserStatus.execute({ userId: user.id, status: to })
      reload()
    } catch (err) {
      setError(err)
    }
  }

  return (
    <section aria-label="Usuarios" className="grid gap-4">
      <Field label="Mostrar" className="max-w-xs">
        <Select value={filter} onChange={(e) => setFilter(e.target.value as UserStatus)}>
          {(Object.keys(STATUS_LABEL) as UserStatus[]).map((s) => (
            <option key={s} value={s}>
              {STATUS_LABEL[s]}
            </option>
          ))}
        </Select>
      </Field>
      <ErrorMessage error={error} />
      {users === null && !error && <Loading />}
      {users?.length === 0 && <EmptyState title="No hay usuarios en este estado." />}
      <ul className="grid gap-3">
        {users?.map((u) => (
          <li
            key={u.id}
            className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200/80 bg-white p-4 shadow-sm shadow-slate-900/5 transition-all duration-200 hover:shadow-md"
          >
            <div className="flex min-w-0 items-center gap-3">
              <span
                className="grid size-10 shrink-0 place-items-center rounded-full bg-brand-100 text-sm font-bold text-brand-800"
                aria-hidden="true"
              >
                {initials(u.fullName)}
              </span>
              <div className="min-w-0">
                <strong className="block truncate text-slate-900">{u.fullName}</strong>
                <div className="truncate text-sm text-slate-500">{u.email}</div>
              </div>
            </div>
            <div className="flex flex-wrap gap-2">
              {u.role === 'ADMIN' ? (
                <Badge tone="accent">Administrador</Badge>
              ) : (
                allowedStatusChanges(u.status).map((to) => (
                  <Button key={to} variant={actionFor(u.status, to).variant} onClick={() => change(u, to)}>
                    {actionFor(u.status, to).label}
                  </Button>
                ))
              )}
            </div>
          </li>
        ))}
      </ul>
    </section>
  )
}
