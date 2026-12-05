import { useCallback, useEffect, useState } from 'react'
import type { ManagedUser, UserStatus } from '@/domain/user/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useUsers(status: UserStatus) {
  const { listUsers } = useUseCases()
  const [users, setUsers] = useState<readonly ManagedUser[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  const reload = useCallback(() => {
    setUsers(null)
    listUsers.execute({ status }).then(setUsers).catch(setError)
  }, [listUsers, status])

  useEffect(reload, [reload])

  return { users, error, reload }
}
