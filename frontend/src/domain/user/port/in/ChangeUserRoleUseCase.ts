import type { ChangeUserRoleCommand } from '../../command'
import type { ManagedUser } from '../../model'

export interface ChangeUserRoleUseCase {
  /** Hace gestor a un usuario o devuelve un gestor a usuario (solo el superadministrador). */
  execute(command: ChangeUserRoleCommand): Promise<ManagedUser>
}
