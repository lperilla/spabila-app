import { CircleCheck, DoorOpen, Users, type LucideIcon } from 'lucide-react'
import type { SiteInfo } from '@/domain/site/model'
import { Logo } from '../components/Logo'
import { Button } from '../kit'

const POINTS: { icon: LucideIcon; title: string; text: string }[] = [
  { icon: DoorOpen, title: 'Espacios abiertos', text: 'Invita a entrar, a utilizar y a compartir las salas de tu comunidad.' },
  { icon: Users, title: 'Personas y lugares', text: 'Une a las personas con los espacios: ve qué hay libre y quién lo usa.' },
  { icon: CircleCheck, title: 'Sencillo y fiable', text: 'Cada sala se reserva una sola vez: sin solapes ni confusiones.' },
]

/** Pantalla de inicio pública: qué es spabila y cómo entrar. Solo presentación. */
export default function Landing({
  site,
  onLogin,
  onRegister,
  onShowPrivacy,
}: {
  site: SiteInfo
  onLogin: () => void
  onRegister: () => void
  onShowPrivacy: () => void
}) {
  return (
    <main id="main" tabIndex={-1} className="min-h-screen bg-slate-50">
      <section className="bg-brand-600 text-white">
        <div className="mx-auto grid max-w-3xl justify-items-center gap-6 px-4 pb-14 pt-12 text-center md:pb-20 md:pt-20">
          <Logo tone="light" size="lg" site={site} />
          <h1 className="text-3xl font-semibold tracking-tight md:text-4xl">Tu espacio, tu momento.</h1>
          <p className="max-w-xl text-lg leading-relaxed text-brand-100">
            Reserva las salas y espacios compartidos de tu comunidad en pocos pasos, desde el móvil o el ordenador.
          </p>
          <div className="flex w-full flex-col gap-3 sm:w-auto sm:flex-row">
            <Button
              onClick={onLogin}
              className="bg-white! text-brand-700! hover:bg-brand-50! sm:min-w-40"
            >
              Entrar
            </Button>
            <Button
              variant="secondary"
              onClick={onRegister}
              className="border-white/60! bg-transparent! text-white! hover:bg-white/10! sm:min-w-40"
            >
              Crear cuenta
            </Button>
          </div>
          <p className="text-sm text-brand-200">Las cuentas nuevas las aprueba un administrador antes de poder reservar.</p>
        </div>
      </section>

      <section aria-label="Qué ofrece" className="mx-auto grid max-w-5xl gap-4 px-4 py-10 sm:grid-cols-3 md:py-14">
        {POINTS.map(({ icon: Icon, title, text }) => (
          <div key={title} className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm shadow-slate-900/5">
            <span className="grid size-11 place-items-center rounded-xl bg-accent-50 text-accent-700">
              <Icon className="size-6" aria-hidden="true" />
            </span>
            <h2 className="mt-3 text-lg font-semibold text-brand-600">{title}</h2>
            <p className="mt-1 text-slate-600">{text}</p>
          </div>
        ))}
      </section>

      <footer className="pb-10 text-center">
        <Button variant="ghost" onClick={onShowPrivacy}>
          Política de privacidad
        </Button>
      </footer>
    </main>
  )
}
