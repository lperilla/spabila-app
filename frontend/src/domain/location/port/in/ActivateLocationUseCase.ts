import type { ManagedLocation } from '../../model'

export interface ActivateLocationUseCase {
  execute(locationId: number): Promise<ManagedLocation>
}
