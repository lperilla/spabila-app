import type { CatalogClosure } from '../../model'

export interface ListCatalogClosuresUseCase {
  execute(locationId: number): Promise<readonly CatalogClosure[]>
}
