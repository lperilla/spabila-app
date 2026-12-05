import { useEffect, useState } from 'react'
import type { UserProfile } from '@/domain/user/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Perfil de la persona con la sesión abierta. `setProfile` guarda el resultado de una edición sin volver a pedirlo. */
export function useProfile() {
  const { getMyProfile } = useUseCases()
  const [profile, setProfile] = useState<UserProfile | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    getMyProfile.execute().then(setProfile).catch(setError)
  }, [getMyProfile])

  return { profile, setProfile, error }
}
