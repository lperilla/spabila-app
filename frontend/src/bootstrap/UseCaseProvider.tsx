import { createContext, useContext, type ReactNode } from 'react'
import type { UseCases } from './container'

const UseCaseContext = createContext<UseCases | null>(null)

export function UseCaseProvider({ useCases, children }: { useCases: UseCases; children: ReactNode }) {
  return <UseCaseContext.Provider value={useCases}>{children}</UseCaseContext.Provider>
}

/** Casos de uso ya construidos. La UI no conoce los adaptadores. */
export function useUseCases(): UseCases {
  const useCases = useContext(UseCaseContext)
  if (!useCases) throw new Error('Falta <UseCaseProvider> en la raíz de la aplicación')
  return useCases
}
