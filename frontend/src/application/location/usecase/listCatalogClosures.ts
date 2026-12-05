import type { CatalogPort } from '@/domain/location/port/out/CatalogPort'
import type { ListCatalogClosuresUseCase } from '@/domain/location/port/in/ListCatalogClosuresUseCase'

export const listCatalogClosuresUseCase = (catalog: CatalogPort): ListCatalogClosuresUseCase => ({
  execute: (locationId) => catalog.listClosures(locationId),
})
