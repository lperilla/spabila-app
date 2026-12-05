import type { CatalogLocation } from '../../model'

export interface ListCatalogUseCase {
  execute(): Promise<readonly CatalogLocation[]>
}
