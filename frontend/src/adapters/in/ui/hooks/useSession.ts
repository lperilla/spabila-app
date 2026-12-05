import { useCallback, useEffect, useState } from 'react'
import type { CurrentUser } from '@/domain/user/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Sesión actual. `me`: `undefined` = comprobando si ya hay sesión; `null` = sin sesión. */
export function useSession() {
  const { getCurrentUser, logoutUser } = useUseCases()
  const [me, setMe] = useState<CurrentUser | null | undefined>(undefined)

  useEffect(() => {
    getCurrentUser
      .execute()
      .then(setMe)
      .catch(() => setMe(null))
  }, [getCurrentUser])

  /** Vuelve a leer a la persona (nombre y foto cambian al editar el perfil). */
  const refresh = useCallback(() => {
    getCurrentUser.execute().then(setMe).catch(() => undefined)
  }, [getCurrentUser])

  const signOut = useCallback(async () => {
    try {
      await logoutUser.execute()
    } finally {
      setMe(null)
    }
  }, [logoutUser])

  return { me, setMe, refresh, signOut }
}
