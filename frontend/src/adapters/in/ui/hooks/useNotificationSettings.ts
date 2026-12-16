import { useEffect, useState } from 'react'
import type { NotificationSettings, NotificationUsage } from '@/domain/notification/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Ajustes globales de correo y cuántos se han enviado. `reload` vuelve a pedir el uso tras un cambio. */
export function useNotificationSettings() {
  const { getNotificationSettings, getNotificationUsage } = useUseCases()
  const [settings, setSettings] = useState<NotificationSettings | null>(null)
  const [usage, setUsage] = useState<NotificationUsage | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    getNotificationSettings.execute().then(setSettings).catch(setError)
    getNotificationUsage.execute().then(setUsage).catch(setError)
  }, [getNotificationSettings, getNotificationUsage])

  return { settings, setSettings, usage, error }
}
