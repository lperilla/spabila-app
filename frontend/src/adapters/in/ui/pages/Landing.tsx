import {
  CalendarPlus,
  CalendarSearch,
  ChevronDown,
  Eye,
  Menu,
  Repeat,
  X,
  type LucideIcon,
} from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import type { SiteInfo } from '@/domain/site/model'
import { Logo } from '../components/Logo'
import { Button } from '../kit'

const NAV = [
  { href: '#funcionalidades', label: 'Funcionalidades' },
  { href: '#casos-de-uso', label: 'Casos de uso' },
  { href: '#como-funciona', label: 'Cómo funciona' },
  { href: '#preguntas', label: 'Preguntas frecuentes' },
] as const

const PROBLEMS = [
  { problem: 'Dos personas reservan la misma sala', solution: 'La disponibilidad está centralizada y se evitan solapamientos.' },
  { problem: 'Nadie sabe cuándo está libre un espacio', solution: 'Consulta el calendario en cualquier momento.' },
  { problem: 'Las reservas se organizan por mensajes y llamadas', solution: 'Cada usuario gestiona sus reservas desde la aplicación.' },
  { problem: 'Las actividades periódicas repiten la misma gestión', solution: 'Programa reservas recurrentes.' },
  { problem: 'Es difícil saber quién utiliza una sala', solution: 'Consulta quién ha reservado el espacio y el motivo.' },
] as const

const FEATURES: { icon: LucideIcon; title: string; text: string }[] = [
  { icon: CalendarSearch, title: 'Disponibilidad de un vistazo', text: 'Un calendario claro con las reservas de cada sala.' },
  { icon: CalendarPlus, title: 'Reserva en pocos pasos', text: 'Sala, fecha, horario y motivo. Así de sencillo.' },
  { icon: Repeat, title: 'Actividades recurrentes', text: 'Reserva una vez y repítela cada semana.' },
  { icon: Eye, title: 'Todo bajo control', text: 'Quién ha reservado, qué actividad y cuándo.' },
]

const USE_CASES = [
  {
    name: 'Parroquia',
    text: 'Catequesis, reuniones y grupos: cada responsable consulta la disponibilidad y reserva sin interferir con los demás.',
  },
  {
    name: 'Empresa',
    text: 'Antes de convocar una reunión, consulta qué salas están libres y reserva la que mejor encaja con el horario.',
  },
  {
    name: 'Asociación',
    text: 'Los talleres de todos los martes se configuran como una reserva recurrente, sin repetir la gestión cada semana.',
  },
] as const

const STEPS = [
  { title: 'Encuentra tu sala', text: 'Consulta los espacios y selecciona el que necesitas.' },
  { title: 'Elige cuándo utilizarla', text: 'Indica la fecha, el horario y el motivo.' },
  { title: 'Reserva y listo', text: 'Confirma y consulta los detalles desde el calendario.' },
] as const

const FAQ = [
  {
    q: '¿Necesito instalar alguna aplicación?',
    a: 'No. Spabila funciona desde el navegador de tu móvil, tablet u ordenador.',
  },
  {
    q: '¿Puedo gestionar varias salas?',
    a: 'Sí. Puedes organizar diferentes espacios y consultar sus reservas desde un único lugar.',
  },
  {
    q: '¿Puedo programar actividades periódicas?',
    a: 'Sí. Spabila permite organizar reservas semanales recurrentes para actividades que se repiten.',
  },
  {
    q: '¿Puedo saber quién ha reservado una sala?',
    a: 'Sí. Las personas con cuenta ven en el calendario el nombre, el tramo y el motivo de cada reserva. El correo nunca se muestra.',
  },
  {
    q: '¿Spabila sirve únicamente para empresas?',
    a: 'No. Está pensada para cualquier organización que necesite coordinar el uso de espacios compartidos.',
  },
] as const

const SECTION = 'scroll-mt-20 px-4 py-14 md:py-20'
const TITLE = 'text-balance text-2xl font-semibold tracking-tight text-brand-600 md:text-3xl'

/** Pantalla de inicio pública y comercial: qué es spabila, para quién y cómo empezar. Solo presentación. */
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
  const [menuOpen, setMenuOpen] = useState(false)
  const menuButton = useRef<HTMLButtonElement>(null)

  // Esc cierra el menú móvil y devuelve el foco a su botón.
  useEffect(() => {
    if (!menuOpen) return
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setMenuOpen(false)
        menuButton.current?.focus()
      }
    }
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [menuOpen])

  return (
    <div className="bg-white motion-safe:scroll-smooth">
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-3 px-4">
          <Logo site={site} compact />
          <nav aria-label="Secciones" className="hidden items-center gap-1 lg:flex">
            {NAV.map((n) => (
              <a
                key={n.href}
                href={n.href}
                className="rounded-lg px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100 hover:text-brand-700"
              >
                {n.label}
              </a>
            ))}
          </nav>
          <div className="flex items-center gap-2">
            <Button variant="ghost" onClick={onLogin} className="hidden sm:inline-flex">
              Iniciar sesión
            </Button>
            <Button onClick={onRegister} className="hidden sm:inline-flex">
              Crear cuenta
            </Button>
            <button
              ref={menuButton}
              type="button"
              aria-expanded={menuOpen}
              aria-controls="menu-movil"
              onClick={() => setMenuOpen((o) => !o)}
              className="grid size-11 place-items-center rounded-xl text-brand-700 hover:bg-slate-100 lg:hidden"
            >
              {menuOpen ? <X className="size-6" aria-hidden="true" /> : <Menu className="size-6" aria-hidden="true" />}
              <span className="sr-only">{menuOpen ? 'Cerrar menú' : 'Abrir menú'}</span>
            </button>
          </div>
        </div>
        {menuOpen && (
          <nav id="menu-movil" aria-label="Menú" className="border-t border-slate-200 bg-white px-4 py-3 lg:hidden">
            <ul className="grid gap-1">
              {NAV.map((n) => (
                <li key={n.href}>
                  <a
                    href={n.href}
                    onClick={() => setMenuOpen(false)}
                    className="flex min-h-11 items-center rounded-lg px-3 font-medium text-slate-800 hover:bg-slate-100"
                  >
                    {n.label}
                  </a>
                </li>
              ))}
            </ul>
            <div className="mt-3 grid gap-2 border-t border-slate-200 pt-3 sm:hidden">
              <Button variant="secondary" onClick={onLogin}>
                Iniciar sesión
              </Button>
              <Button onClick={onRegister}>Crear cuenta</Button>
            </div>
          </nav>
        )}
      </header>

      <main id="main" tabIndex={-1}>
        <section className="bg-brand-600 px-4 pb-14 pt-14 text-center text-white md:pb-20 md:pt-20">
          <div className="mx-auto grid max-w-3xl justify-items-center gap-5">
            <p className="text-xs font-semibold tracking-[0.12em] text-accent-500">GESTIÓN DE ESPACIOS COMPARTIDOS</p>
            <h1 className="text-balance text-4xl font-semibold tracking-tight md:text-5xl">
              Tus espacios, mejor organizados.
            </h1>
            <p className="max-w-xl text-lg leading-relaxed text-brand-100">
              Reserva salas, consulta su disponibilidad y organiza tus actividades desde un único lugar. Sin reservas
              duplicadas, sin confusiones y sin complicaciones.
            </p>
            <div className="flex w-full flex-col gap-3 sm:w-auto sm:flex-row">
              <Button onClick={onRegister} className="bg-white! text-brand-700! hover:bg-brand-50! sm:min-w-44">
                Crear cuenta
              </Button>
              <a
                href="#como-funciona"
                className="inline-flex min-h-11 items-center justify-center rounded-xl border border-white/60 px-5 font-semibold text-white hover:bg-white/10"
              >
                Descubre cómo funciona
              </a>
            </div>
            <p className="text-sm text-brand-200">Las cuentas nuevas las aprueba un administrador antes de poder reservar.</p>
            <CalendarPreview />
          </div>
        </section>

        <section id="problemas" aria-labelledby="problemas-titulo" className={SECTION}>
          <div className="mx-auto max-w-3xl">
            <h2 id="problemas-titulo" className={`${TITLE} text-center`}>
              Organizar espacios no debería ser un problema.
            </h2>
            <p className="mt-2 text-center text-slate-600">¿Te suena alguna de estas situaciones?</p>
            <ul className="mt-8 grid gap-3">
              {PROBLEMS.map((p) => (
                <li
                  key={p.problem}
                  className="grid gap-1 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm shadow-slate-900/5 sm:grid-cols-2 sm:gap-6"
                >
                  <p className="font-medium text-slate-900">{p.problem}</p>
                  <p className="text-slate-600">
                    <span className="sr-only">Solución: </span>
                    <span aria-hidden="true" className="mr-1 font-semibold text-accent-700">
                      →
                    </span>
                    {p.solution}
                  </p>
                </li>
              ))}
            </ul>
            <p className="mt-8 text-center text-lg font-medium text-brand-600">
              Menos tiempo organizando. Más tiempo para lo importante.
            </p>
          </div>
        </section>

        <section id="funcionalidades" aria-labelledby="funcionalidades-titulo" className={`${SECTION} bg-slate-50`}>
          <div className="mx-auto max-w-5xl">
            <h2 id="funcionalidades-titulo" className={`${TITLE} text-center`}>
              Todo lo que necesitas para gestionar tus espacios.
            </h2>
            <p className="mt-2 text-center text-slate-600">
              Una forma sencilla de organizar salas, personas y actividades desde un único lugar.
            </p>
            <ul className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              {FEATURES.map(({ icon: Icon, title, text }) => (
                <li key={title} className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm shadow-slate-900/5">
                  <span className="grid size-11 place-items-center rounded-xl bg-accent-50 text-accent-700">
                    <Icon className="size-6" aria-hidden="true" />
                  </span>
                  <h3 className="mt-3 text-lg font-semibold text-brand-600">{title}</h3>
                  <p className="mt-1 text-slate-600">{text}</p>
                </li>
              ))}
            </ul>
          </div>
        </section>

        <section id="casos-de-uso" aria-labelledby="casos-titulo" className={SECTION}>
          <div className="mx-auto max-w-5xl">
            <h2 id="casos-titulo" className={`${TITLE} text-center`}>
              Diferentes espacios. Una misma forma de organizarlos.
            </h2>
            <p className="mt-2 text-center text-slate-600">
              Da igual si gestionas una sala o varias. Lo importante es que todos sepan cuándo y cómo pueden utilizarlas.
            </p>
            <ul className="mt-8 grid gap-4 md:grid-cols-3">
              {USE_CASES.map((c) => (
                <li key={c.name} className="rounded-2xl border border-slate-200 bg-white p-5">
                  <h3 className="text-lg font-semibold text-brand-600">{c.name}</h3>
                  <p className="mt-1 text-slate-600">{c.text}</p>
                </li>
              ))}
            </ul>
            <p className="mt-4 text-center text-sm text-slate-600">Escenarios ilustrativos, no casos de clientes reales.</p>
          </div>
        </section>

        <section id="como-funciona" aria-labelledby="como-titulo" className={`${SECTION} bg-slate-50`}>
          <div className="mx-auto max-w-4xl">
            <h2 id="como-titulo" className={`${TITLE} text-center`}>
              Empieza a organizar tus espacios en tres sencillos pasos.
            </h2>
            <ol className="mt-8 grid gap-6 md:grid-cols-3">
              {STEPS.map((s, i) => (
                <li key={s.title} className="flex gap-4 md:block md:text-center">
                  <span
                    aria-hidden="true"
                    className="grid size-10 shrink-0 place-items-center rounded-full bg-brand-600 font-semibold text-white md:mx-auto"
                  >
                    {i + 1}
                  </span>
                  <div className="md:mt-3">
                    <h3 className="text-lg font-semibold text-brand-600">{s.title}</h3>
                    <p className="text-slate-600">{s.text}</p>
                  </div>
                </li>
              ))}
            </ol>
            <p className="mt-8 text-center font-medium text-brand-600">Todo organizado desde tu móvil u ordenador.</p>
          </div>
        </section>

        <section id="preguntas" aria-labelledby="preguntas-titulo" className={SECTION}>
          <div className="mx-auto max-w-2xl">
            <h2 id="preguntas-titulo" className={`${TITLE} text-center`}>
              Preguntas frecuentes
            </h2>
            <div className="mt-8 divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
              {FAQ.map((f) => (
                <details key={f.q} className="group px-4">
                  <summary className="flex min-h-14 cursor-pointer list-none items-center justify-between gap-3 py-3 font-medium text-slate-900 [&::-webkit-details-marker]:hidden">
                    {f.q}
                    <ChevronDown
                      className="size-5 shrink-0 text-slate-600 transition-transform group-open:rotate-180 motion-reduce:transition-none"
                      aria-hidden="true"
                    />
                  </summary>
                  <p className="pb-4 text-slate-600">{f.a}</p>
                </details>
              ))}
            </div>
          </div>
        </section>

        <section aria-labelledby="cierre-titulo" className="bg-brand-600 px-4 py-14 text-center text-white md:py-20">
          <div className="mx-auto grid max-w-2xl justify-items-center gap-4">
            <h2 id="cierre-titulo" className="text-balance text-2xl font-semibold tracking-tight md:text-3xl">
              Dedica menos tiempo a organizar salas y más a lo que realmente importa.
            </h2>
            <p className="text-brand-100">
              Centraliza tus reservas, evita confusiones y mantén tus actividades organizadas.
            </p>
            <div className="flex w-full flex-col gap-3 sm:w-auto sm:flex-row">
              <Button onClick={onRegister} className="bg-white! text-brand-700! hover:bg-brand-50! sm:min-w-44">
                Crear cuenta
              </Button>
              <Button
                variant="secondary"
                onClick={onLogin}
                className="border-white/60! bg-transparent! text-white! hover:bg-white/10! sm:min-w-44"
              >
                Iniciar sesión
              </Button>
            </div>
          </div>
        </section>
      </main>

      <footer className="border-t border-slate-200 px-4 py-8">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 text-center text-sm text-slate-600 md:flex-row md:text-left">
          <Logo site={site} compact />
          <nav aria-label="Pie de página" className="flex flex-wrap justify-center gap-x-4 gap-y-1">
            {NAV.map((n) => (
              <a key={n.href} href={n.href} className="rounded px-1 py-2 hover:text-brand-700 hover:underline">
                {n.label}
              </a>
            ))}
            <button type="button" onClick={onShowPrivacy} className="rounded px-1 py-2 hover:text-brand-700 hover:underline">
              Política de privacidad
            </button>
          </nav>
          <p>Spabila. Tus espacios, mejor organizados.</p>
        </div>
      </footer>
    </div>
  )
}

/** Ilustración del calendario con reservas de ejemplo (no es una captura ni datos reales). */
function CalendarPreview() {
  const events = [
    { col: 2, row: 2, label: 'Catequesis', cls: 'border-sky-500 bg-sky-100' },
    { col: 3, row: 2, label: 'Reunión', cls: 'border-violet-500 bg-violet-100' },
    { col: 4, row: 3, label: 'Grupo', cls: 'border-emerald-500 bg-emerald-100' },
    { col: 2, row: 4, label: 'Taller', cls: 'border-amber-500 bg-amber-100' },
  ]
  const hours = ['17:00', '18:00', '19:00']
  const days = ['Lun', 'Mié', 'Vie']
  return (
    <figure className="mt-6 w-full max-w-md">
      <div
        role="img"
        aria-label="Ilustración de un calendario semanal con cuatro reservas de ejemplo en distintas salas"
        className="grid grid-cols-[2.5rem_repeat(3,1fr)] gap-1 rounded-2xl bg-white p-3 text-left text-xs text-slate-600"
      >
        <span />
        {days.map((d) => (
          <span key={d} className="font-medium">
            {d}
          </span>
        ))}
        {hours.map((h, r) => (
          <div key={h} className="contents">
            <span className="pt-1">{h}</span>
            {days.map((d, c) => {
              const ev = events.find((e) => e.col === c + 2 && e.row === r + 2)
              return ev ? (
                <span key={d} className={`rounded-md border-l-4 px-1.5 py-1 font-medium text-brand-700 ${ev.cls}`}>
                  {ev.label}
                </span>
              ) : (
                <span key={d} className="rounded-md bg-slate-50" />
              )
            })}
          </div>
        ))}
      </div>
      <figcaption className="mt-2 text-xs text-brand-200">Ilustración con reservas de ejemplo.</figcaption>
    </figure>
  )
}
