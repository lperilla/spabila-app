import type { ListSpacesUseCase } from '@/domain/space/port/in/ListSpacesUseCase'
import type { SpacePort } from '@/domain/space/port/out/SpacePort'

export const listSpacesUseCase = (spaces: SpacePort): ListSpacesUseCase => ({
  execute: () => spaces.list(),
})
