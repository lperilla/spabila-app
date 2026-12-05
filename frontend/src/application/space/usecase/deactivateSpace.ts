import type { DeactivateSpaceUseCase } from '@/domain/space/port/in/DeactivateSpaceUseCase'
import type { SpacePort } from '@/domain/space/port/out/SpacePort'

export const deactivateSpaceUseCase = (spaces: SpacePort): DeactivateSpaceUseCase => ({
  execute: (spaceId) => spaces.setActive(spaceId, false),
})
