import { forwardRef, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes } from 'react'
import { AlertCircle, ChevronDown, Inbox, Loader2 } from 'lucide-react'

// ---------- Botones ----------

export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger'

const buttonBase =
  'inline-flex min-h-11 items-center justify-center gap-2 rounded-xl px-4 text-sm font-semibold transition-all duration-200 ' +
  'active:scale-[0.98] disabled:cursor-not-allowed disabled:opacity-50 disabled:active:scale-100'

const buttonVariants: Record<ButtonVariant, string> = {
  primary: 'bg-brand-600 text-white shadow-sm shadow-brand-600/20 hover:bg-brand-700 active:bg-brand-800',
  secondary: 'border border-slate-300 bg-white text-slate-800 shadow-sm hover:border-slate-400 hover:bg-slate-50 active:bg-slate-100',
  ghost: 'text-brand-700 hover:bg-brand-50 active:bg-brand-100',
  danger: 'border border-red-200 bg-white text-red-700 hover:bg-red-50 active:bg-red-100',
}

export const buttonClass = (variant: ButtonVariant = 'primary', extra = '') =>
  `${buttonBase} ${buttonVariants[variant]} ${extra}`.trim()

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant
  /** Muestra un spinner y marca el botón como ocupado (no se puede pulsar). */
  loading?: boolean
  icon?: ReactNode
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(function Button(
  { variant = 'primary', loading = false, icon, className = '', children, disabled, type = 'button', ...rest },
  ref,
) {
  return (
    <button
      ref={ref}
      type={type}
      className={buttonClass(variant, className)}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...rest}
    >
      {loading ? <Loader2 className="size-4 animate-spin" aria-hidden="true" /> : icon}
      {children}
    </button>
  )
})

// ---------- Campos de formulario ----------

export const fieldClass =
  'block w-full min-h-11 rounded-xl border border-slate-300 bg-white px-3 text-base text-slate-900 shadow-sm ' +
  'transition-all duration-200 placeholder:text-slate-400 hover:border-slate-400 ' +
  'focus:border-brand-600 focus:outline-none focus:ring-4 focus:ring-brand-600/15 disabled:bg-slate-100 disabled:text-slate-500'

export const Input = forwardRef<HTMLInputElement, InputHTMLAttributes<HTMLInputElement>>(function Input(
  { className = '', ...rest },
  ref,
) {
  return <input ref={ref} className={`${fieldClass} ${className}`.trim()} {...rest} />
})

/** Desplegable nativo (mejor en móvil) con una flecha propia. Va dentro de un <label>. */
export function Select({ className = '', children, ...rest }: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <span className="relative block">
      <select className={`${fieldClass} appearance-none pr-10 ${className}`.trim()} {...rest}>
        {children}
      </select>
      <ChevronDown
        className="pointer-events-none absolute right-3 top-1/2 size-4 -translate-y-1/2 text-slate-500"
        aria-hidden="true"
      />
    </span>
  )
}

/** Etiqueta + control. El texto de la etiqueta forma parte del nombre accesible del control. */
export function Field({ label, children, className = '' }: { label: ReactNode; children: ReactNode; className?: string }) {
  return (
    <label className={`grid min-w-0 gap-1.5 text-sm font-semibold text-slate-700 ${className}`.trim()}>
      {label}
      {children}
    </label>
  )
}

// ---------- Contenedores y estados ----------

export function Card({
  children,
  className = '',
  as: Tag = 'section',
  ...rest
}: {
  children: ReactNode
  className?: string
  as?: 'section' | 'article' | 'div'
} & Omit<React.HTMLAttributes<HTMLElement>, 'className'>) {
  return (
    <Tag
      className={`rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm shadow-slate-900/5 ${className}`.trim()}
      {...rest}
    >
      {children}
    </Tag>
  )
}

/** Sub-panel dentro de una tarjeta (formularios en línea, editores). */
export function Panel({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <div className={`grid gap-4 rounded-xl border border-slate-200 bg-slate-50 p-4 ${className}`.trim()}>{children}</div>
}

type BadgeTone = 'neutral' | 'accent' | 'warn'
const badgeTones: Record<BadgeTone, string> = {
  neutral: 'bg-slate-100 text-slate-700 ring-slate-200',
  accent: 'bg-brand-50 text-brand-800 ring-brand-200',
  warn: 'bg-amber-50 text-amber-900 ring-amber-200',
}
export function Badge({ children, tone = 'neutral' }: { children: ReactNode; tone?: BadgeTone }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${badgeTones[tone]}`}>
      {children}
    </span>
  )
}

export function Skeleton({ className = '' }: { className?: string }) {
  return <div className={`animate-pulse rounded-xl bg-slate-200/70 ${className}`.trim()} aria-hidden="true" />
}

/** Marcador de carga accesible: el texto solo se anuncia a lectores de pantalla. */
export function Loading({ label = 'Cargando…', rows = 3 }: { label?: string; rows?: number }) {
  return (
    <div role="status" className="grid gap-3">
      <span className="sr-only">{label}</span>
      {Array.from({ length: rows }, (_, i) => (
        <Skeleton key={i} className="h-16" />
      ))}
    </div>
  )
}

export function EmptyState({ title, children, icon }: { title: string; children?: ReactNode; icon?: ReactNode }) {
  return (
    <div className="grid justify-items-center gap-2 rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-10 text-center">
      <span className="grid size-12 place-items-center rounded-full bg-slate-100 text-slate-500">
        {icon ?? <Inbox className="size-6" aria-hidden="true" />}
      </span>
      <p className="font-semibold text-slate-800">{title}</p>
      {children && <div className="grid justify-items-center gap-3 text-sm text-slate-500">{children}</div>}
    </div>
  )
}

/** <main> de cada pantalla: destino del enlace de salto y del foco al cambiar de pantalla. */
export function Page({
  children,
  width = 'md',
  className = '',
}: {
  children: ReactNode
  width?: 'sm' | 'md' | 'wide'
  className?: string
}) {
  const max = { sm: 'max-w-md', md: 'max-w-3xl', wide: 'max-w-6xl' }[width]
  return (
    <main
      id="main"
      tabIndex={-1}
      className={`mx-auto w-full ${max} px-4 pb-28 pt-6 md:pb-12 md:pt-8 ${className}`.trim()}
    >
      {children}
    </main>
  )
}

export function PageTitle({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="mb-5 flex flex-wrap items-end justify-between gap-3">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">{title}</h1>
      {children}
    </div>
  )
}

export function Muted({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <p className={`text-sm text-slate-500 ${className}`.trim()}>{children}</p>
}

export { AlertCircle }
