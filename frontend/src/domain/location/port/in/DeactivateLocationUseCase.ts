import type { ManagedLocation } from '../../model'

export interface DeactivateLocationUseCase {
  execute(locationId: number): Promise<ManagedLocation>
}
