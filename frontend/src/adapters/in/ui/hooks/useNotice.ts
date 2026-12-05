import { useState } from 'react'

/** Estado de aviso de cada tarjeta: así un error de una no se mezcla con el de otra. */
export function useNotice() {
  const [error, setError] = useState<unknown>(null)
  const [ok, setOk] = useState<string | null>(null)
  return {
    error,
    ok,
    clear: () => {
      setError(null)
      setOk(null)
    },
    fail: setError,
    done: setOk,
  }
}
