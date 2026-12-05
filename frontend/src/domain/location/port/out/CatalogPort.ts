import type { CatalogClosure, CatalogLocation } from '../../model'

export interface CatalogPort {
  listCatalog(): Promise<readonly CatalogLocation[]>
  listClosures(locationId: number): Promise<readonly CatalogClosure[]>
}
