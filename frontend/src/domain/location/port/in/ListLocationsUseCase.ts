import type { ManagedLocation } from '../../model'

export interface ListLocationsUseCase {
  execute(): Promise<readonly ManagedLocation[]>
}
