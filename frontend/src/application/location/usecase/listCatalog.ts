import type { CatalogPort } from '@/domain/location/port/out/CatalogPort'
import type { ListCatalogUseCase } from '@/domain/location/port/in/ListCatalogUseCase'

export const listCatalogUseCase = (catalog: CatalogPort): ListCatalogUseCase => ({
  execute: () => catalog.listCatalog(),
})
