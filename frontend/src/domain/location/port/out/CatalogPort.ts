import type { CatalogClosure, CatalogLocation, CatalogRecurringClosure } from '../../model'

export interface CatalogPort {
  listCatalog(): Promise<readonly CatalogLocation[]>
  listClosures(locationId: number): Promise<readonly CatalogClosure[]>
  listRecurringClosures(locationId: number): Promise<readonly CatalogRecurringClosure[]>
}
