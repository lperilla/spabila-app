import { KeyboardEvent, ReactNode } from 'react'

interface TabsProps<T extends string> {
  /** Nombre accesible de la lista de pestañas. */
  label: string
  idPrefix: string
  tabs: readonly { id: T; label: string }[]
  value: T
  onChange: (id: T) => void
  children: ReactNode
}

/** Pestañas accesibles: roles ARIA, flechas/Inicio/Fin para moverse y foco solo en la pestaña activa. */
export default function Tabs<T extends string>({ label, idPrefix, tabs, value, onChange, children }: TabsProps<T>) {
  function onKeyDown(e: KeyboardEvent<HTMLDivElement>) {
    const index = tabs.findIndex((t) => t.id === value)
    let next = index
    if (e.key === 'ArrowRight') next = (index + 1) % tabs.length
    else if (e.key === 'ArrowLeft') next = (index - 1 + tabs.length) % tabs.length
    else if (e.key === 'Home') next = 0
    else if (e.key === 'End') next = tabs.length - 1
    else return
    e.preventDefault()
    onChange(tabs[next].id)
    document.getElementById(`${idPrefix}-tab-${tabs[next].id}`)?.focus()
  }

  return (
    <>
      <div
        className="mb-5 flex max-w-full gap-1 overflow-x-auto rounded-2xl bg-slate-200/60 p-1"
        role="tablist"
        aria-label={label}
        onKeyDown={onKeyDown}
      >
        {tabs.map((t) => {
          const selected = value === t.id
          return (
            <button
              key={t.id}
              id={`${idPrefix}-tab-${t.id}`}
              role="tab"
              type="button"
              aria-selected={selected}
              aria-controls={`${idPrefix}-panel`}
              tabIndex={selected ? 0 : -1}
              onClick={() => onChange(t.id)}
              className={`min-h-11 flex-1 whitespace-nowrap rounded-xl px-4 text-sm font-semibold transition-all duration-200 ${
                selected
                  ? 'bg-white text-brand-700 shadow-sm'
                  : 'text-slate-600 hover:bg-white/60 hover:text-slate-900 active:bg-white/80'
              }`}
            >
              {t.label}
            </button>
          )
        })}
      </div>
      <div role="tabpanel" id={`${idPrefix}-panel`} aria-labelledby={`${idPrefix}-tab-${value}`}>
        {children}
      </div>
    </>
  )
}
