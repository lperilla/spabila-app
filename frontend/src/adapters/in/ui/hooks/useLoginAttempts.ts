import { useCallback, useEffect, useRef, useState } from 'react'
import type { SearchLoginAttemptsQuery } from '@/domain/user/command'
import type { LoginAttemptsPage } from '@/domain/user/loginAttempt'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Una página de intentos de acceso fallidos. Conserva la anterior mientras llega la nueva (sin parpadeos al paginar). */
export function useLoginAttempts(query: SearchLoginAttemptsQuery) {
  const { searchLoginAttempts } = useUseCases()
  const [result, setResult] = useState<LoginAttemptsPage | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [loading, setLoading] = useState(true)
  const [version, setVersion] = useState(0)

  // Las fechas son objetos nuevos en cada render: la clave estable evita consultas repetidas.
  const key = JSON.stringify(query)
  const latest = useRef(query)
  latest.current = query

  useEffect(() => {
    let current = true
    setLoading(true)
    searchLoginAttempts
      .execute(latest.current)
      .then((page) => {
        if (!current) return
        setResult(page)
        setError(null)
      })
      .catch((err) => current && setError(err))
      .finally(() => current && setLoading(false))
    return () => {
      current = false
    }
  }, [searchLoginAttempts, key, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])

  return { result, error, loading, reload }
}
