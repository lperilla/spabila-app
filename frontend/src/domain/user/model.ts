export type UserStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'BLOCKED'

export type UserRole = 'ADMIN' | 'USER'

/** Persona con la sesión abierta. */
export interface CurrentUser {
  readonly id: number
  readonly email: string
  readonly fullName: string
  readonly role: UserRole
}

/** Resultado de pedir acceso: la cuenta queda pendiente hasta que un administrador la apruebe. */
export interface Registration {
  readonly status: UserStatus
}

export interface ManagedUser {
  readonly id: number
  readonly email: string
  readonly fullName: string
  readonly role: UserRole
  readonly status: UserStatus
}

/** Transiciones de estado que permite el dominio (el servidor las vuelve a comprobar). */
const TRANSITIONS: Record<UserStatus, readonly UserStatus[]> = {
  PENDING: ['ACTIVE', 'REJECTED'],
  REJECTED: ['ACTIVE'],
  ACTIVE: ['BLOCKED'],
  BLOCKED: ['ACTIVE'],
}

export const allowedStatusChanges = (status: UserStatus): readonly UserStatus[] => TRANSITIONS[status]
