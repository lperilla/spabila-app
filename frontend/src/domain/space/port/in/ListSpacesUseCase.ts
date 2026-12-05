import type { ManagedSpace } from '../../model'

export interface ListSpacesUseCase {
  execute(): Promise<readonly ManagedSpace[]>
}
