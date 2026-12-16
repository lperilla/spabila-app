import { ArrowLeft } from 'lucide-react'
import { FormEvent, useState } from 'react'
import type { CurrentUser } from '@/domain/user/model'
import { checkPassword } from '@/domain/user/passwordPolicy'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { ErrorMessage, OkMessage } from '../components/Message'
import PasswordRequirements, { passwordIssueText } from '../components/PasswordRequirements'
import Tabs from '../components/Tabs'
import TurnstileWidget from '../components/TurnstileWidget'
import { useCaptchaConfig } from '../hooks/useCaptchaConfig'
import type { SiteInfo } from '@/domain/site/model'
import { Logo } from '../components/Logo'
import { Button, Card, Field, Input, Muted, Page } from '../kit'

const MODES = [
  { id: 'login', label: 'Entrar' },
  { id: 'register', label: 'Crear cuenta' },
] as const

export default function Auth({
  site,
  onLoggedIn,
  onShowPrivacy,
  onBack,
  initialMode = 'login',
}: {
  site: SiteInfo
  onLoggedIn: (me: CurrentUser) => void
  onShowPrivacy: () => void
  onBack?: () => void
  initialMode?: 'login' | 'register'
}) {
  const { authenticateUser, registerUser } = useUseCases()
  const [mode, setMode] = useState<'login' | 'register'>(initialMode)
  const [email, setEmail] = useState('')
  const [fullName, setFullName] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [done, setDone] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const captcha = useCaptchaConfig()
  const [captchaToken, setCaptchaToken] = useState<string | null>(null)
  // El token es de un solo uso: tras cada intento se monta un widget nuevo.
  const [captchaRound, setCaptchaRound] = useState(0)
  const [captchaUnavailable, setCaptchaUnavailable] = useState(false)
  const needsCaptcha = mode === 'register' && captcha?.siteKey != null
  const captchaPending = mode === 'register' && (captcha === undefined || (needsCaptcha && captchaToken === null))

  function renewCaptcha() {
    setCaptchaToken(null)
    setCaptchaRound((round) => round + 1)
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setDone(null)
    if (mode === 'register') {
      const issues = checkPassword(password, { email, fullName })
      if (issues.length > 0) {
        setError(new Error(passwordIssueText(issues)))
        return
      }
    }
    setBusy(true)
    try {
      if (mode === 'login') {
        onLoggedIn(await authenticateUser.execute({ email, password }))
      } else {
        await registerUser.execute({ email, fullName, password, captchaToken: captchaToken ?? undefined })
        setDone('Solicitud enviada. Un administrador debe aprobar tu cuenta antes de que puedas reservar.')
        setMode('login')
        setPassword('')
      }
    } catch (err) {
      setError(err)
    } finally {
      if (mode === 'register') renewCaptcha()
      setBusy(false)
    }
  }

  return (
    <Page width="sm" className="pt-10 md:pt-16">
      {onBack && (
        <Button variant="ghost" icon={<ArrowLeft className="size-4" aria-hidden="true" />} onClick={onBack} className="-ml-3 mb-2">
          Volver al inicio
        </Button>
      )}
      <div className="mb-8 grid justify-items-center gap-3 text-center">
        <h1 className="max-w-full">
          <Logo size="lg" site={site} />
        </h1>
        <Muted>Tu espacio, tu momento.</Muted>
      </div>
      <Card className="p-6">
        <Tabs label="Acceso" idPrefix="auth" tabs={MODES} value={mode} onChange={setMode}>
          <form onSubmit={submit} className="grid gap-4">
            {mode === 'register' && (
              <Field label="Nombre y apellidos">
                <Input
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                  maxLength={150}
                  autoComplete="name"
                />
              </Field>
            )}
            <Field label="Correo electrónico">
              <Input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
                autoComplete="username"
              />
            </Field>
            <Field
              label={
                <>
                  Contraseña
                </>
              }
            >
              <Input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                maxLength={72}
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                aria-describedby={mode === 'register' ? 'auth-password-requirements' : undefined}
              />
            </Field>
            {mode === 'register' && <PasswordRequirements id="auth-password-requirements" password={password} />}
            {needsCaptcha && captcha.siteKey && (
              <TurnstileWidget
                key={captchaRound}
                siteKey={captcha.siteKey}
                onToken={setCaptchaToken}
                onUnavailable={() => setCaptchaUnavailable(true)}
              />
            )}
            {needsCaptcha && captchaUnavailable && (
              <ErrorMessage error={new Error('No se pudo cargar la comprobación anti-bots. Desactiva el bloqueador de contenido y recarga la página.')} />
            )}
            <ErrorMessage error={error} />
            <OkMessage text={done} />
            <Button type="submit" loading={busy} disabled={captchaPending} className="w-full">
              {mode === 'login' ? 'Entrar' : 'Solicitar acceso'}
            </Button>
          </form>
        </Tabs>
      </Card>
      <div className="mt-5 grid justify-items-center gap-1 text-center">
        {mode === 'register' && (
          <Muted>Al solicitar acceso aceptas el tratamiento de tus datos descrito en la política de privacidad.</Muted>
        )}
        <Button variant="ghost" onClick={onShowPrivacy}>
          Política de privacidad
        </Button>
      </div>
    </Page>
  )
}
