import type { ListCatalogRecurringClosuresUseCase } from '@/domain/location/port/in/ListCatalogRecurringClosuresUseCase'
import type { CatalogPort } from '@/domain/location/port/out/CatalogPort'

export const listCatalogRecurringClosuresUseCase = (catalog: CatalogPort): ListCatalogRecurringClosuresUseCase => ({
  execute: (locationId) => catalog.listRecurringClosures(locationId),
})
