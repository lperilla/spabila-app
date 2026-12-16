import { PASSWORD_LIMITS } from './passwordPolicy'

export type UserStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'BLOCKED'

/** SUPER_ADMIN: superadministrador; ADMIN: gestor (sitio, lugares, reservas y usuarios); USER: usuario. */
export type UserRole = 'SUPER_ADMIN' | 'ADMIN' | 'USER'

/** Gestor o superadministrador: ve «Administración». */
export const isAdmin = (role: UserRole): boolean => role !== 'USER'

export const isSuperAdmin = (role: UserRole): boolean => role === 'SUPER_ADMIN'

/** A quién puede aprobar o bloquear cada rol (el servidor lo vuelve a comprobar). */
export function canManage(actor: UserRole, target: UserRole): boolean {
  if (actor === 'SUPER_ADMIN') return target !== 'SUPER_ADMIN'
  if (actor === 'ADMIN') return target === 'USER'
  return false
}

/** Persona con la sesión abierta. */
export interface CurrentUser {
  readonly id: number
  readonly email: string
  readonly fullName: string
  readonly role: UserRole
  /** Dirección de su foto, si la tiene (cambia al cambiarla, para no usar una antigua de la caché). */
  readonly photoUrl?: string
  /** Su contraseña es temporal (la fijó un administrador): debe cambiarla antes de seguir. */
  readonly mustChangePassword?: boolean
}

/** Lo que la persona ve y edita de sí misma. Teléfono y cargo son opcionales. */
export interface UserProfile {
  readonly id: number
  readonly email: string
  readonly fullName: string
  readonly phone?: string
  readonly jobTitle?: string
  readonly role: UserRole
  readonly photoUrl?: string
}

export const PROFILE_LIMITS = { fullName: 150, phone: 30, jobTitle: 100, password: { min: PASSWORD_LIMITS.min, max: 72 } } as const

/** Resultado de pedir acceso: la cuenta queda pendiente hasta que un administrador la apruebe. */
/** Captcha del registro: `siteKey` nula si el servidor no lo pide. */
export interface CaptchaConfig {
  readonly siteKey: string | null
}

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
