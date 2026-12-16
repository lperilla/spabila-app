import { CalendarDays, CalendarRange, LogOut, Settings, ShieldCheck, type LucideIcon } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { isAdmin } from '@/domain/user/model'
import { useSession } from './hooks/useSession'
import { useSiteInfo } from './hooks/useSiteInfo'
import Admin from './pages/admin/Admin'
import Auth from './pages/Auth'
import Calendar from './pages/Calendar'
import ChangeTemporaryPassword from './pages/ChangeTemporaryPassword'
import Landing from './pages/Landing'
import MyBookings from './pages/MyBookings'
import Profile from './pages/Profile'
import Privacy from './pages/Privacy'
import Avatar from './components/Avatar'
import { Logo } from './components/Logo'
import { Loading, Page } from './kit'

type View = 'book' | 'mine' | 'admin' | 'privacy' | 'profile'

export default function App() {
  const { me, setMe, refresh, signOut: endSession } = useSession()
  const { site, setSite } = useSiteInfo()
  // Sin sesión: portada → acceso (entrar o crear cuenta) o política de privacidad (se vuelve a donde se estaba).
  const [guest, setGuest] = useState<{ screen: 'landing' | 'auth' | 'privacy'; mode: 'login' | 'register'; from: 'landing' | 'auth' }>({
    screen: 'landing',
    mode: 'login',
    from: 'landing',
  })
  const [view, setView] = useState<View>('book')

  // Al cambiar de pantalla: título propio y foco al contenido, para que lectores de pantalla y teclado
  // se enteren del cambio (no hay recarga de página).
  const screen = me === undefined ? 'loading' : me === null ? guest.screen : me.mustChangePassword ? 'password' : view
  const previousScreen = useRef('loading')
  useEffect(() => {
    const titles: Record<string, string> = {
      landing: 'Tu espacio, tu momento',
      auth: 'Acceso',
      book: 'Calendario',
      mine: 'Mis reservas',
      admin: 'Administración',
      privacy: 'Política de privacidad',
      profile: 'Mi perfil',
      password: 'Elige tu contraseña',
    }
    document.title = `${titles[screen] ?? 'Spabila'} · Spabila`
    // No se roba el foco en la carga inicial: así el primer Tab sigue llegando al enlace de salto.
    if (previousScreen.current !== 'loading' && previousScreen.current !== screen) {
      document.getElementById('main')?.focus({ preventScroll: true })
    }
    previousScreen.current = screen
  }, [screen])

  async function signOut() {
    try {
      await endSession()
    } finally {
      setView('book')
      setGuest({ screen: 'landing', mode: 'login', from: 'landing' })
    }
  }

  if (me === undefined) {
    return (
      <Page width="wide">
        <Loading label="Cargando…" rows={2} />
      </Page>
    )
  }
  if (me === null) {
    return (
      <>
        <SkipLink />
        {guest.screen === 'privacy' ? (
          <Privacy onBack={() => setGuest((g) => ({ ...g, screen: g.from }))} />
        ) : guest.screen === 'auth' ? (
          <Auth
            site={site}
            key={guest.mode}
            initialMode={guest.mode}
            onLoggedIn={setMe}
            onShowPrivacy={() => setGuest((g) => ({ ...g, screen: 'privacy', from: 'auth' }))}
            onBack={() => setGuest((g) => ({ ...g, screen: 'landing' }))}
          />
        ) : (
          <Landing
            site={site}
            onLogin={() => setGuest((g) => ({ ...g, screen: 'auth', mode: 'login' }))}
            onRegister={() => setGuest((g) => ({ ...g, screen: 'auth', mode: 'register' }))}
            onShowPrivacy={() => setGuest((g) => ({ ...g, screen: 'privacy', from: 'landing' }))}
          />
        )}
      </>
    )
  }

  if (me.mustChangePassword) {
    return (
      <>
        <SkipLink />
        <header className="bg-brand-600">
          <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-3 px-4">
            <Logo tone="light" compact site={site} />
            <button
              type="button"
              onClick={signOut}
              className="flex min-h-11 items-center gap-2 rounded-xl px-3 text-sm font-semibold text-white hover:bg-white/10"
            >
              <LogOut className="size-5" aria-hidden="true" />
              Salir
            </button>
          </div>
        </header>
        <ChangeTemporaryPassword me={me} onChanged={refresh} />
      </>
    )
  }

  return (
    <>
      <SkipLink />
      <header className="sticky top-0 z-30">
        {/* Franja de marca: icono de spabila, la compañía del sitio y la persona. */}
        <div className="bg-brand-600">
          <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-3 px-4">
            <Logo tone="light" compact site={site} />
            <button
              type="button"
              aria-current={view === 'profile' ? 'page' : undefined}
              onClick={() => setView('profile')}
              className={`flex min-h-11 items-center gap-2 rounded-xl px-1.5 text-sm font-medium text-white transition-colors md:px-2 ${
                view === 'profile' ? 'bg-white/15' : 'hover:bg-white/10'
              }`}
            >
              <Avatar name={me.fullName} src={me.photoUrl} size="sm" />
              {/* El nombre accesible incluye siempre «Mi perfil» y el nombre, aunque en móvil solo se vea la foto. */}
              <span className="sr-only">Mi perfil: </span>
              <span className="sr-only sm:not-sr-only sm:max-w-[9rem] sm:truncate">{me.fullName}</span>
            </button>
          </div>
        </div>
        {/* Una sola navegación: barra inferior fija en móvil, pestañas bajo la franja de marca desde 768 px. */}
        <div className="md:border-b md:border-slate-200 md:bg-white">
          <nav
            aria-label="Principal"
            className="pb-safe fixed inset-x-0 bottom-0 z-30 flex border-t border-slate-200 bg-white shadow-[0_-4px_16px_rgb(15_23_42/0.06)] md:static md:mx-auto md:max-w-6xl md:gap-1 md:border-0 md:px-3 md:shadow-none"
          >
            <NavItem icon={CalendarRange} label="Calendario" active={view === 'book'} onClick={() => setView('book')} />
            <NavItem icon={CalendarDays} label="Mis reservas" active={view === 'mine'} onClick={() => setView('mine')} />
            {isAdmin(me.role) && (
              <NavItem icon={Settings} label="Administración" active={view === 'admin'} onClick={() => setView('admin')} />
            )}
            <NavItem icon={ShieldCheck} label="Privacidad" active={view === 'privacy'} onClick={() => setView('privacy')} />
            <NavItem icon={LogOut} label="Salir" onClick={signOut} />
          </nav>
        </div>
      </header>
      {view === 'admin' && isAdmin(me.role) ? (
        <Admin role={me.role} site={site} onSiteChange={setSite} />
      ) : view === 'mine' ? (
        <MyBookings onGoToCalendar={() => setView('book')} />
      ) : view === 'privacy' ? (
        <Privacy />
      ) : view === 'profile' ? (
        <Profile onChanged={refresh} />
      ) : (
        <Calendar />
      )}
    </>
  )
}

function NavItem({
  icon: Icon,
  label,
  active = false,
  onClick,
}: {
  icon: LucideIcon
  label: string
  active?: boolean
  onClick: () => void
}) {
  return (
    <button
      type="button"
      aria-current={active ? 'page' : undefined}
      onClick={onClick}
      className={`flex min-h-14 flex-1 flex-col items-center justify-center gap-0.5 px-1 py-1.5 text-xs font-semibold transition-all duration-200 md:min-h-12 md:flex-none md:flex-row md:gap-2 md:border-b-2 md:px-3 md:text-sm ${
        active
          ? 'text-brand-700 md:border-accent-500'
          : 'text-slate-600 hover:text-slate-900 active:bg-slate-100 md:border-transparent md:hover:border-slate-300 md:active:bg-transparent'
      }`}
    >
      <Icon className="size-5" aria-hidden="true" />
      {label}
    </button>
  )
}

function SkipLink() {
  return (
    <a
      href="#main"
      className="absolute left-3 top-[-4rem] z-50 rounded-xl border-2 border-brand-600 bg-white px-4 py-2 font-semibold text-brand-700 shadow-lg focus:top-3"
    >
      Saltar al contenido
    </a>
  )
}
