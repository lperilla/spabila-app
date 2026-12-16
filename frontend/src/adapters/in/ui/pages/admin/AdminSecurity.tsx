import { useEffect, useMemo, useState } from 'react'
import { Trash2, X } from 'lucide-react'
import type { LoginAttemptLock, LoginAttemptSort } from '@/domain/user/command'
import {
  clearFilters,
  DEFAULT_LOGIN_ATTEMPTS_FILTER,
  hasActiveFilters,
  LOGIN_ATTEMPT_PAGE_SIZES,
  toCriteria,
  toSearchQuery,
  withFilter,
  type LoginAttempt,
  type LoginAttemptsFilter,
} from '@/domain/user/loginAttempt'
import { pageRange } from '@/domain/booking/myBookingsFilter'
import { formatInZone } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { useLoginAttempts } from '../../hooks/useLoginAttempts'
import { useDebouncedValue } from '../../hooks/useDebouncedValue'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import Pagination from '@/adapters/in/ui/components/Pagination'
import { Badge, Button, Card, EmptyState, Field, Input, Loading, Muted, Select } from '@/adapters/in/ui/kit'

const LOCK_LABEL: Record<LoginAttemptLock, string> = {
  ALL: 'Todos',
  LOCKED: 'Bloqueados ahora',
  NOT_LOCKED: 'Con fallos, sin bloqueo',
}

const SORT_LABEL: Record<LoginAttemptSort, string> = {
  LAST_FAILURE: 'Último fallo',
  EMAIL: 'Correo',
  FAILURES: 'Número de fallos',
  LOCKED_UNTIL: 'Fin del bloqueo',
}

/** Lo que se confirma antes de borrar: todo lo que cumple los filtros (`all`) o nada. */
type Confirm = 'all' | null

/** Seguridad (solo superadministrador): intentos de acceso fallidos y bloqueos, con filtros, orden, paginación y borrado. */
export default function AdminSecurity() {
  const { deleteLoginAttempts } = useUseCases()
  const timeZone = useMemo(() => Intl.DateTimeFormat().resolvedOptions().timeZone, [])
  const [filter, setFilter] = useState<LoginAttemptsFilter>(DEFAULT_LOGIN_ATTEMPTS_FILTER)
  const [text, setText] = useState('')
  const debouncedText = useDebouncedValue(text)
  const query = useMemo(() => toSearchQuery(filter, timeZone), [filter, timeZone])
  const { result, error: loadError, loading, reload } = useLoginAttempts(query)
  const [confirm, setConfirm] = useState<Confirm>(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const [actionError, setActionError] = useState<unknown>(null)
  const error = actionError ?? loadError

  useEffect(() => {
    setFilter((f) => (f.text === debouncedText.trim() ? f : withFilter(f, { text: debouncedText.trim() })))
  }, [debouncedText])

  // Si al borrar la página actual se queda vacía, vuelve a la última que exista.
  useEffect(() => {
    if (result && result.items.length === 0 && result.page > 0) {
      setFilter((f) => ({ ...f, page: pageRange({ ...result, count: 0 }).pages - 1 }))
    }
  }, [result])

  const active = hasActiveFilters({ ...filter, text })
  const change = (c: Partial<Omit<LoginAttemptsFilter, 'page'>>) => {
    setConfirm(null)
    setFilter((f) => withFilter(f, c))
  }

  async function remove(email: string | null) {
    setActionError(null)
    setNotice(null)
    setBusy(true)
    try {
      const criteria = toCriteria(filter, timeZone)
      const deleted = await deleteLoginAttempts.execute(
        email === null ? criteria : { text: '', lock: 'ALL', minFailures: null, from: null, to: null, email },
      )
      setConfirm(null)
      setNotice(
        email === null
          ? `Se ${deleted === 1 ? 'ha borrado 1 registro' : `han borrado ${deleted} registros`}.`
          : `Se ha borrado el registro de ${email}: ya puede volver a intentarlo.`,
      )
      reload()
    } catch (err) {
      setActionError(err)
    } finally {
      setBusy(false)
    }
  }

  const when = (d: Date) => formatInZone(d.toISOString(), timeZone)
  const total = result?.total ?? 0

  return (
    <section aria-label="Seguridad" className="grid gap-4">
      <p className="text-sm text-slate-600">
        Accesos con contraseña incorrecta. Tras 5 fallos seguidos, el correo queda bloqueado 15 minutos. Los registros se
        borran solos al día siguiente.
      </p>
      <Card>
        <form
          role="search"
          aria-label="Filtrar intentos de acceso"
          className="grid gap-3 sm:grid-cols-2 lg:grid-cols-6"
          onSubmit={(e) => e.preventDefault()}
        >
          <Field label="Estado" className="lg:col-span-2">
            <Select value={filter.lock} onChange={(e) => change({ lock: e.target.value as LoginAttemptLock })}>
              {(Object.keys(LOCK_LABEL) as LoginAttemptLock[]).map((k) => (
                <option key={k} value={k}>{LOCK_LABEL[k]}</option>
              ))}
            </Select>
          </Field>
          <Field label="Fallo desde">
            <Input type="date" value={filter.fromDate} max={filter.toDate || undefined} onChange={(e) => change({ fromDate: e.target.value })} />
          </Field>
          <Field label="Fallo hasta">
            <Input type="date" value={filter.toDate} min={filter.fromDate || undefined} onChange={(e) => change({ toDate: e.target.value })} />
          </Field>
          <Field label="Mínimo de fallos">
            <Input type="number" min={1} inputMode="numeric" value={filter.minFailures} onChange={(e) => change({ minFailures: e.target.value })} />
          </Field>
          <Field label="Correo" className="sm:col-span-2 lg:col-span-2">
            <Input type="search" value={text} maxLength={100} placeholder="Buscar en el correo" onChange={(e) => { setConfirm(null); setText(e.target.value) }} />
          </Field>
          <Field label="Ordenar por" className="lg:col-span-2">
            <Select value={filter.sort} onChange={(e) => change({ sort: e.target.value as LoginAttemptSort })}>
              {(Object.keys(SORT_LABEL) as LoginAttemptSort[]).map((k) => (
                <option key={k} value={k}>{SORT_LABEL[k]}</option>
              ))}
            </Select>
          </Field>
          <Field label="Sentido">
            <Select value={filter.descending ? 'desc' : 'asc'} onChange={(e) => change({ descending: e.target.value === 'desc' })}>
              <option value="desc">Descendente</option>
              <option value="asc">Ascendente</option>
            </Select>
          </Field>
          <div className="flex items-end">
            <Button
              variant="ghost"
              className="w-full"
              disabled={!active}
              onClick={() => { setConfirm(null); setText(''); setFilter(clearFilters) }}
              icon={<X className="size-4" aria-hidden="true" />}
            >
              Limpiar filtros
            </Button>
          </div>
        </form>
      </Card>

      <ErrorMessage error={error} />
      <OkMessage text={notice} />
      {result === null && !error && <Loading />}
      {result && result.total === 0 && !loading && (
        <EmptyState title={active ? 'Ningún registro cumple los filtros.' : 'No hay intentos de acceso fallidos.'} />
      )}

      {result && result.total > 0 && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <Muted>{total === 1 ? '1 registro' : `${total} registros`}{active ? ' con estos filtros' : ''}</Muted>
            <Button variant="danger" disabled={busy} onClick={() => setConfirm('all')} icon={<Trash2 className="size-4" aria-hidden="true" />}>
              {active ? `Borrar los ${total} filtrados` : `Borrar todos (${total})`}
            </Button>
          </div>
          {confirm === 'all' && (
            <div role="group" aria-label="Confirmar borrado" className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-900">
              <p>
                {active ? (
                  <>¿Borrar los <strong>{total}</strong> registros que cumplen los filtros (no solo los de esta página)?</>
                ) : (
                  <>¿Borrar <strong>todos los {total}</strong> registros?</>
                )}{' '}
                Se levantarán los bloqueos y no se puede deshacer.
              </p>
              <div className="mt-2 flex flex-wrap gap-2">
                <Button variant="danger" loading={busy} onClick={() => remove(null)}>Sí, borrar</Button>
                <Button variant="secondary" disabled={busy} onClick={() => setConfirm(null)}>Cancelar</Button>
              </div>
            </div>
          )}
          <ul className="grid gap-3" aria-busy={loading || undefined}>
            {result.items.map((a) => (
              <Row key={a.email} attempt={a} when={when} busy={busy} onDelete={() => remove(a.email)} />
            ))}
          </ul>
          <Pagination
            page={result.page}
            size={result.size}
            total={result.total}
            count={result.items.length}
            sizes={LOGIN_ATTEMPT_PAGE_SIZES}
            onPage={(page) => { setConfirm(null); setFilter((f) => ({ ...f, page })) }}
            onSize={(size) => change({ size })}
          />
        </>
      )}
    </section>
  )
}

function Row({ attempt: a, when, busy, onDelete }: { attempt: LoginAttempt; when: (d: Date) => string; busy: boolean; onDelete: () => void }) {
  return (
    <li className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200/80 bg-white p-4 shadow-sm shadow-slate-900/5">
      <div className="min-w-0">
        <strong className="block break-all text-slate-900">{a.email}</strong>
        <dl className="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-sm text-slate-600">
          <div className="flex gap-1">
            <dt className="text-slate-500">Fallos:</dt>
            <dd>{a.failures}</dd>
          </div>
          <div className="flex gap-1">
            <dt className="text-slate-500">Último fallo:</dt>
            <dd>{when(a.lastFailureAt)}</dd>
          </div>
        </dl>
      </div>
      <div className="flex flex-wrap items-center gap-2">
        {a.locked && a.lockedUntil ? <Badge tone="warn">Bloqueado hasta {when(a.lockedUntil)}</Badge> : <Badge>Sin bloqueo</Badge>}
        <Button variant={a.locked ? 'primary' : 'secondary'} disabled={busy} onClick={onDelete} aria-label={`${a.locked ? 'Desbloquear' : 'Borrar el registro de'} ${a.email}`}>
          {a.locked ? 'Desbloquear' : 'Borrar'}
        </Button>
      </div>
    </li>
  )
}
