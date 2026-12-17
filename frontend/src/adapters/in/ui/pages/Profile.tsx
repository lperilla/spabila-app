import { Camera, ShieldCheck, Trash2 } from 'lucide-react'
import { FormEvent, useRef, useState } from 'react'
import type { NotificationPreferences } from '@/domain/notification/model'
import { isAdmin, PROFILE_LIMITS, type UserProfile } from '@/domain/user/model'
import { checkPassword } from '@/domain/user/passwordPolicy'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import Avatar from '../components/Avatar'
import CheckOption from '../components/CheckOption'
import PasswordRequirements, { passwordIssueText } from '../components/PasswordRequirements'
import { ErrorMessage, OkMessage } from '../components/Message'
import { useNotice } from '../hooks/useNotice'
import { useNotificationPreferences } from '../hooks/useNotificationPreferences'
import { useProfile } from '../hooks/useProfile'
import { ACCEPT_PHOTOS, prepareAvatar } from '../imageResize'
import { Button, Card, Field, Input, Loading, Muted, Page, PageTitle } from '../kit'

export default function Profile({ onChanged, onShowPrivacy }: { onChanged: () => void; onShowPrivacy: () => void }) {
  const { profile, setProfile, error: loadError } = useProfile()

  return (
    <Page width="wide">
      <PageTitle title="Mi perfil" />
      {loadError ? (
        <ErrorMessage error={loadError} />
      ) : !profile ? (
        <Loading label="Cargando tu perfil…" rows={3} />
      ) : (
        <div className="grid items-start gap-4 lg:grid-cols-2">
          <PhotoCard
            profile={profile}
            onChange={(p) => {
              setProfile(p)
              onChanged()
            }}
          />
          <DataCard
            profile={profile}
            onChange={(p) => {
              setProfile(p)
              onChanged()
            }}
          />
          <NotificationsCard profile={profile} />
          <PasswordCard profile={profile} />
          <PrivacyCard onShowPrivacy={onShowPrivacy} />
        </div>
      )}
    </Page>
  )
}

function PrivacyCard({ onShowPrivacy }: { onShowPrivacy: () => void }) {
  return (
    <Card aria-labelledby="profile-privacy">
      <h2 id="profile-privacy" className="mb-1 text-lg font-bold text-slate-900">
        Privacidad
      </h2>
      <Muted className="mb-4">
        Tus datos personales, tu foto y tus avisos por correo los gestionas en esta página. La política de privacidad
        explica qué datos guarda el servicio y para qué; también está disponible sin iniciar sesión.
      </Muted>
      <Button variant="secondary" onClick={onShowPrivacy} icon={<ShieldCheck className="size-4" aria-hidden="true" />}>
        Ver la política de privacidad
      </Button>
    </Card>
  )
}

function NotificationsCard({ profile }: { profile: UserProfile }) {
  const { updateNotificationPreferences } = useUseCases()
  const { preferences, setPreferences, error: loadError } = useNotificationPreferences()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const [draft, setDraft] = useState<NotificationPreferences | null>(null)
  const current = draft ?? preferences

  function set(change: Partial<NotificationPreferences>) {
    if (current) setDraft({ ...current, ...change })
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!current) return
    notice.clear()
    setBusy(true)
    try {
      const saved = await updateNotificationPreferences.execute(current)
      setPreferences(saved)
      setDraft(null)
      notice.done('Preferencias de correo guardadas.')
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card aria-labelledby="profile-notifications">
      <h2 id="profile-notifications" className="mb-1 text-lg font-bold text-slate-900">
        Avisos por correo
      </h2>
      <Muted className="mb-4">
        Los avisos de tu cuenta y de seguridad (aprobación, bloqueo, cambio de contraseña) se envían siempre.
      </Muted>
      {loadError ? (
        <ErrorMessage error={loadError} />
      ) : !current ? (
        <Loading label="Cargando tus preferencias…" rows={2} />
      ) : (
        <form onSubmit={submit} className="grid gap-3">
          <CheckOption
            checked={current.notifyOwnActions}
            onChange={(v) => set({ notifyOwnActions: v })}
            title="Avisarme de lo que hago yo"
            description="Un correo cuando creas, cambias o cancelas tus propias reservas o editas tu perfil."
          />
          <CheckOption
            checked={current.notifyBookings}
            onChange={(v) => set({ notifyBookings: v })}
            title="Avisarme si otra persona cambia mis reservas"
            description="Por ejemplo, cuando un gestor mueve o cancela una reserva tuya."
          />
          <CheckOption
            checked={current.attachInvite}
            onChange={(v) => set({ attachInvite: v })}
            title="Adjuntar la invitación de calendario"
            description="El archivo .ics añade o actualiza la reserva en tu calendario. Solo va en los avisos de reservas que recibas."
          />
          {isAdmin(profile.role) && (
            <CheckOption
              checked={current.notifyAdminAlerts}
              onChange={(v) => set({ notifyAdminAlerts: v })}
              title="Avisarme de solicitudes de acceso nuevas"
              description="Un correo cada vez que alguien pide una cuenta."
            />
          )}
          <ErrorMessage error={notice.error} />
          <OkMessage text={notice.ok} />
          <div>
            <Button type="submit" loading={busy} disabled={draft === null}>
              Guardar preferencias
            </Button>
          </div>
        </form>
      )}
    </Card>
  )
}

function PhotoCard({ profile, onChange }: { profile: UserProfile; onChange: (p: UserProfile) => void }) {
  const { setProfilePhoto, removeProfilePhoto } = useUseCases()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const input = useRef<HTMLInputElement>(null)

  async function run(action: () => Promise<UserProfile>, message: string) {
    notice.clear()
    setBusy(true)
    try {
      onChange(await action())
      notice.done(message)
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  function pick(file: File | undefined) {
    if (input.current) input.current.value = '' // permite elegir de nuevo el mismo fichero
    if (file) void run(async () => setProfilePhoto.execute({ photo: await prepareAvatar(file) }), 'Foto actualizada.')
  }

  return (
    <Card aria-labelledby="profile-photo">
      <h2 id="profile-photo" className="mb-4 text-lg font-bold text-slate-900">
        Foto de perfil
      </h2>
      <div className="flex flex-wrap items-center gap-4">
        <Avatar name={profile.fullName} src={profile.photoUrl} size="xl" label="Tu foto de perfil" />
        <div className="grid gap-2">
          <div className="flex flex-wrap gap-2">
            <input
              ref={input}
              type="file"
              accept={ACCEPT_PHOTOS}
              className="sr-only"
              aria-label="Elegir foto de perfil"
              tabIndex={-1}
              onChange={(e) => pick(e.target.files?.[0])}
            />
            <Button
              variant="secondary"
              loading={busy}
              icon={<Camera className="size-4" aria-hidden="true" />}
              onClick={() => input.current?.click()}
            >
              {profile.photoUrl ? 'Cambiar foto' : 'Subir foto'}
            </Button>
            {profile.photoUrl && (
              <Button
                variant="danger"
                disabled={busy}
                icon={<Trash2 className="size-4" aria-hidden="true" />}
                onClick={() => run(() => removeProfilePhoto.execute(), 'Foto eliminada.')}
              >
                Quitar foto
              </Button>
            )}
          </div>
          <Muted>JPEG, PNG o WebP. Se recorta a un cuadrado. Solo la ves tú y quien administra el servicio.</Muted>
        </div>
      </div>
      <div className="mt-3 grid gap-3">
        <ErrorMessage error={notice.error} />
        <OkMessage text={notice.ok} />
      </div>
    </Card>
  )
}

function DataCard({ profile, onChange }: { profile: UserProfile; onChange: (p: UserProfile) => void }) {
  const { updateProfile } = useUseCases()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const [fullName, setFullName] = useState(profile.fullName)
  const [phone, setPhone] = useState(profile.phone ?? '')
  const [jobTitle, setJobTitle] = useState(profile.jobTitle ?? '')

  async function submit(e: FormEvent) {
    e.preventDefault()
    notice.clear()
    if (!fullName.trim()) {
      notice.fail(new Error('El nombre es obligatorio.'))
      return
    }
    setBusy(true)
    try {
      const saved = await updateProfile.execute({ fullName, phone, jobTitle })
      onChange(saved)
      setFullName(saved.fullName)
      setPhone(saved.phone ?? '')
      setJobTitle(saved.jobTitle ?? '')
      notice.done('Datos guardados.')
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card aria-labelledby="profile-data">
      <h2 id="profile-data" className="mb-4 text-lg font-bold text-slate-900">
        Datos personales
      </h2>
      <form onSubmit={submit} className="grid gap-4">
        <Field label="Correo electrónico">
          <Input value={profile.email} readOnly aria-describedby="profile-email-help" />
        </Field>
        <Muted className="-mt-2">
          <span id="profile-email-help">El correo es tu acceso y no se puede cambiar desde aquí.</span>
        </Muted>
        <Field label="Nombre y apellidos">
          <Input
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            required
            maxLength={PROFILE_LIMITS.fullName}
            autoComplete="name"
          />
        </Field>
        <Field label="Teléfono (opcional)">
          <Input
            type="tel"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            maxLength={PROFILE_LIMITS.phone}
            autoComplete="tel"
          />
        </Field>
        <Field label="Cargo (opcional)">
          <Input
            value={jobTitle}
            onChange={(e) => setJobTitle(e.target.value)}
            maxLength={PROFILE_LIMITS.jobTitle}
            autoComplete="organization-title"
          />
        </Field>
        <ErrorMessage error={notice.error} />
        <OkMessage text={notice.ok} />
        <Button type="submit" loading={busy} className="sm:justify-self-start">
          Guardar cambios
        </Button>
      </form>
    </Card>
  )
}

/** Cambio de contraseña propia. También lo usa la pantalla del cambio obligatorio de una contraseña temporal. */
export function PasswordCard({ profile, onChanged }: { profile: Pick<UserProfile, 'email' | 'fullName'>; onChanged?: () => void }) {
  const { changePassword } = useUseCases()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [repeat, setRepeat] = useState('')

  async function submit(e: FormEvent) {
    e.preventDefault()
    notice.clear()
    if (next !== repeat) {
      notice.fail(new Error('Las dos contraseñas nuevas no coinciden.'))
      return
    }
    const issues = checkPassword(next, { email: profile.email, fullName: profile.fullName })
    if (issues.length > 0) {
      notice.fail(new Error(passwordIssueText(issues)))
      return
    }
    setBusy(true)
    try {
      await changePassword.execute({ currentPassword: current, newPassword: next })
      setCurrent('')
      setNext('')
      setRepeat('')
      notice.done('Contraseña cambiada.')
      onChanged?.()
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  const { max } = PROFILE_LIMITS.password
  return (
    <Card aria-labelledby="profile-password">
      <h2 id="profile-password" className="mb-4 text-lg font-bold text-slate-900">
        Cambiar contraseña
      </h2>
      <form onSubmit={submit} className="grid gap-4">
        <Field label="Contraseña actual">
          <Input
            type="password"
            value={current}
            onChange={(e) => setCurrent(e.target.value)}
            required
            maxLength={max}
            autoComplete="current-password"
          />
        </Field>
        <Field label="Contraseña nueva">
          <Input
            type="password"
            value={next}
            onChange={(e) => setNext(e.target.value)}
            required
            maxLength={max}
            autoComplete="new-password"
            aria-describedby="profile-password-requirements"
          />
        </Field>
        <PasswordRequirements id="profile-password-requirements" password={next} />
        <Field label="Repite la contraseña nueva">
          <Input
            type="password"
            value={repeat}
            onChange={(e) => setRepeat(e.target.value)}
            required
            maxLength={max}
            autoComplete="new-password"
          />
        </Field>
        <ErrorMessage error={notice.error} />
        <OkMessage text={notice.ok} />
        <Button type="submit" loading={busy} className="sm:justify-self-start">
          Cambiar contraseña
        </Button>
      </form>
    </Card>
  )
}
