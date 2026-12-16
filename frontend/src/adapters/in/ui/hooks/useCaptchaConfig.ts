import { useEffect, useState } from 'react'
import type { CaptchaConfig } from '@/domain/user/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/**
 * Captcha del registro. `undefined` = consultando; `siteKey` nula = no se pide captcha. Si no se puede leer se
 * sigue sin widget: si el servidor lo exige, rechazará el registro con su mensaje.
 */
export function useCaptchaConfig(): CaptchaConfig | undefined {
  const { getCaptchaConfig } = useUseCases()
  const [config, setConfig] = useState<CaptchaConfig | undefined>(undefined)

  useEffect(() => {
    getCaptchaConfig
      .execute()
      .then(setConfig)
      .catch(() => setConfig({ siteKey: null }))
  }, [getCaptchaConfig])

  return config
}
