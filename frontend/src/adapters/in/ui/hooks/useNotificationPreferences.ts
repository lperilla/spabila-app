import { useEffect, useState } from 'react'
import type { NotificationPreferences } from '@/domain/notification/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Preferencias de correo de la persona con la sesión abierta. `setPreferences` guarda el resultado de una edición. */
export function useNotificationPreferences() {
  const { getNotificationPreferences } = useUseCases()
  const [preferences, setPreferences] = useState<NotificationPreferences | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    getNotificationPreferences.execute().then(setPreferences).catch(setError)
  }, [getNotificationPreferences])

  return { preferences, setPreferences, error }
}
