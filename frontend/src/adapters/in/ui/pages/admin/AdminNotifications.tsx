import { FormEvent, useState } from 'react'
import type { NotificationSettings } from '@/domain/notification/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import CheckOption from '@/adapters/in/ui/components/CheckOption'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import { useNotice } from '@/adapters/in/ui/hooks/useNotice'
import { useNotificationSettings } from '@/adapters/in/ui/hooks/useNotificationSettings'
import { Button, Card, Loading, Muted } from '@/adapters/in/ui/kit'

/** Ajustes globales del envío de correos y cuántos se han enviado (solo el superadministrador). */
export default function AdminNotifications() {
  const { updateNotificationSettings } = useUseCases()
  const { settings, setSettings, usage, error: loadError } = useNotificationSettings()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const [draft, setDraft] = useState<NotificationSettings | null>(null)
  const current = draft ?? settings

  function set(change: Partial<NotificationSettings>) {
    if (current) setDraft({ ...current, ...change })
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!current) return
    notice.clear()
    setBusy(true)
    try {
      const saved = await updateNotificationSettings.execute(current)
      setSettings(saved)
      setDraft(null)
      notice.done('Ajustes de correo guardados.')
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="grid items-start gap-4 lg:grid-cols-2">
      <Card aria-labelledby="notif-settings">
        <h2 id="notif-settings" className="mb-1 text-lg font-bold text-slate-900">
          Envío de correos
        </h2>
        <Muted className="mb-4">
          Lo que se apaga aquí no se envía a nadie. Cada persona decide además qué avisos opcionales quiere recibir desde
          «Mi perfil».
        </Muted>
        {loadError ? (
          <ErrorMessage error={loadError} />
        ) : !current ? (
          <Loading label="Cargando los ajustes…" rows={2} />
        ) : (
          <form onSubmit={submit} className="grid gap-3">
            <CheckOption
              checked={current.emailsEnabled}
              onChange={(v) => set({ emailsEnabled: v })}
              title="Enviar correos"
              description="Interruptor general. Apagado, no se envía ningún correo, tampoco los de cuenta y seguridad."
            />
            <CheckOption
              checked={current.bookingsEnabled}
              onChange={(v) => set({ bookingsEnabled: v })}
              disabled={!current.emailsEnabled}
              title="Avisos de reservas"
              description="Reserva creada, serie, modificada, finalizada, ampliada o cancelada."
            />
            <CheckOption
              checked={current.adminAlertsEnabled}
              onChange={(v) => set({ adminAlertsEnabled: v })}
              disabled={!current.emailsEnabled}
              title="Avisos a los gestores de solicitudes nuevas"
              description="Un correo a cada gestor cuando alguien pide una cuenta."
            />
            <ErrorMessage error={notice.error} />
            <OkMessage text={notice.ok} />
            <div>
              <Button type="submit" loading={busy} disabled={draft === null}>
                Guardar ajustes
              </Button>
            </div>
          </form>
        )}
      </Card>

      <Card aria-labelledby="notif-usage">
        <h2 id="notif-usage" className="mb-3 text-lg font-bold text-slate-900">
          Correos enviados
        </h2>
        {usage ? (
          <dl className="grid gap-3 sm:grid-cols-2">
            <div className="rounded-xl bg-slate-50 p-4">
              <dt className="text-sm text-slate-600">Últimas 24 horas</dt>
              <dd className="text-2xl font-bold text-slate-900">{usage.sentLast24Hours}</dd>
            </div>
            <div className="rounded-xl bg-slate-50 p-4">
              <dt className="text-sm text-slate-600">Últimos 14 días</dt>
              <dd className="text-2xl font-bold text-slate-900">{usage.sentLast14Days}</dd>
            </div>
          </dl>
        ) : (
          <Loading label="Cargando el uso…" rows={1} />
        )}
        <Muted className="mt-3">
          Sirve para vigilar el límite del plan de tu proveedor de correo. La bandeja solo conserva lo enviado 14 días.
        </Muted>
      </Card>
    </div>
  )
}
