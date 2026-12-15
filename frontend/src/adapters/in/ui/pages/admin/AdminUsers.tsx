import { useState } from 'react'
import { Check, Copy } from 'lucide-react'
import {
  allowedStatusChanges,
  canManage,
  isSuperAdmin,
  type ManagedUser,
  type UserRole,
  type UserStatus,
} from '@/domain/user/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useUsers } from '../../hooks/useUsers'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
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

const ROLE_LABEL: Record<UserRole, string> = { SUPER_ADMIN: 'Superadministrador', ADMIN: 'Gestor', USER: 'Usuario' }

const initials = (name: string) =>
  name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase())
    .join('')

/** Lo que se muestra bajo una persona: confirmar una acción destructiva o la contraseña temporal recién creada. */
type Panel =
  | { kind: 'delete' | 'reset'; userId: number }
  | { kind: 'temporary'; userId: number; password: string }

export default function AdminUsers({ role }: { role: UserRole }) {
  const superAdmin = isSuperAdmin(role)
  const [filter, setFilter] = useState<UserStatus>('PENDING')
  const { changeUserStatus, changeUserRole, deleteUser, resetUserPassword } = useUseCases()
  const [panel, setPanel] = useState<Panel | null>(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const { users, error: loadError, reload } = useUsers(filter)
  const [actionError, setError] = useState<unknown>(null)
  const error = actionError ?? loadError

  async function change(user: ManagedUser, to: UserStatus) {
    setError(null)
    setNotice(null)
    try {
      await changeUserStatus.execute({ userId: user.id, status: to })
      reload()
    } catch (err) {
      setError(err)
    }
  }

  async function changeRole(user: ManagedUser, to: 'ADMIN' | 'USER') {
    setError(null)
    setNotice(null)
    try {
      await changeUserRole.execute({ userId: user.id, role: to })
      setNotice(
        to === 'ADMIN'
          ? `${user.fullName} es ahora gestor: gestiona el sitio, los lugares, las reservas y los usuarios.`
          : `${user.fullName} vuelve a ser usuario.`,
      )
      reload()
    } catch (err) {
      setError(err)
    }
  }

  async function remove(user: ManagedUser) {
    setError(null)
    setBusy(true)
    try {
      await deleteUser.execute({ userId: user.id })
      setPanel(null)
      setNotice(`Se ha eliminado la cuenta de ${user.fullName} y todas sus reservas.`)
      reload()
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  async function reset(user: ManagedUser) {
    setError(null)
    setBusy(true)
    try {
      const password = await resetUserPassword.execute({ userId: user.id })
      setPanel({ kind: 'temporary', userId: user.id, password })
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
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
      <OkMessage text={notice} />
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
              {u.role !== 'USER' && <Badge tone="accent">{ROLE_LABEL[u.role]}</Badge>}
              {canManage(role, u.role) && (
                <>
                  {allowedStatusChanges(u.status).map((to) => (
                    <Button key={to} variant={actionFor(u.status, to).variant} onClick={() => change(u, to)}>
                      {actionFor(u.status, to).label}
                    </Button>
                  ))}
                  {superAdmin && u.status === 'ACTIVE' && (
                    <Button variant="secondary" onClick={() => changeRole(u, u.role === 'ADMIN' ? 'USER' : 'ADMIN')}>
                      {u.role === 'ADMIN' ? 'Quitar de gestores' : 'Hacer gestor'}
                    </Button>
                  )}
                  {superAdmin && u.status === 'ACTIVE' && (
                    <Button variant="secondary" onClick={() => setPanel({ kind: 'reset', userId: u.id })}>
                      Restablecer contraseña
                    </Button>
                  )}
                  {superAdmin && (
                    <Button variant="danger" onClick={() => setPanel({ kind: 'delete', userId: u.id })}>
                      Eliminar
                    </Button>
                  )}
                </>
              )}
            </div>
            {panel?.userId === u.id && (
              <UserPanel
                panel={panel}
                user={u}
                busy={busy}
                onCancel={() => setPanel(null)}
                onDelete={() => remove(u)}
                onReset={() => reset(u)}
              />
            )}
          </li>
        ))}
      </ul>
    </section>
  )
}

function UserPanel({
  panel,
  user,
  busy,
  onCancel,
  onDelete,
  onReset,
}: {
  panel: Panel
  user: ManagedUser
  busy: boolean
  onCancel: () => void
  onDelete: () => void
  onReset: () => void
}) {
  const [copied, setCopied] = useState(false)

  if (panel.kind === 'temporary') {
    const copy = async () => {
      try {
        await navigator.clipboard.writeText(panel.password)
        setCopied(true)
      } catch {
        setCopied(false) // sin permiso del navegador: la persona puede seleccionarla y copiarla a mano
      }
    }
    return (
      <div role="status" className="w-full rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">
        <p>
          Contraseña temporal de <strong>{user.fullName}</strong>. Solo se muestra ahora: entrégasela por un canal
          seguro. Tendrá que cambiarla al entrar y sus sesiones abiertas se han cerrado.
        </p>
        <div className="mt-2 flex flex-wrap items-center gap-2">
          <code className="select-all rounded-lg bg-white px-3 py-2 font-mono text-base font-bold tracking-wide">
            {panel.password}
          </code>
          <Button variant="secondary" onClick={copy}>
            {copied ? <Check className="size-4" aria-hidden="true" /> : <Copy className="size-4" aria-hidden="true" />}
            {copied ? 'Copiada' : 'Copiar'}
          </Button>
          <Button variant="secondary" onClick={onCancel}>
            Ya la he anotado
          </Button>
        </div>
      </div>
    )
  }

  const isDelete = panel.kind === 'delete'
  return (
    <div role="group" aria-label={isDelete ? 'Confirmar eliminación' : 'Confirmar restablecimiento'} className="w-full rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-900">
      <p>
        {isDelete ? (
          <>
            ¿Eliminar la cuenta de <strong>{user.fullName}</strong>? Se borrarán también <strong>todas sus
            reservas</strong> (pasadas y futuras) y no se puede deshacer.
          </>
        ) : (
          <>
            ¿Restablecer la contraseña de <strong>{user.fullName}</strong>? Se generará una contraseña temporal, se
            cerrarán sus sesiones abiertas y tendrá que cambiarla al entrar.
          </>
        )}
      </p>
      <div className="mt-2 flex flex-wrap gap-2">
        <Button variant="danger" loading={busy} onClick={isDelete ? onDelete : onReset}>
          {isDelete ? 'Sí, eliminar' : 'Sí, restablecer'}
        </Button>
        <Button variant="secondary" onClick={onCancel} disabled={busy}>
          Cancelar
        </Button>
      </div>
    </div>
  )
}
