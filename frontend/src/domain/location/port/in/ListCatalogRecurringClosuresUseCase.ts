import type { CatalogRecurringClosure } from '../../model'

export interface ListCatalogRecurringClosuresUseCase {
  execute(locationId: number): Promise<readonly CatalogRecurringClosure[]>
}
