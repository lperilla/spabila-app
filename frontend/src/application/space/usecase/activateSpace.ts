import type { ActivateSpaceUseCase } from '@/domain/space/port/in/ActivateSpaceUseCase'
import type { SpacePort } from '@/domain/space/port/out/SpacePort'

export const activateSpaceUseCase = (spaces: SpacePort): ActivateSpaceUseCase => ({
  execute: (spaceId) => spaces.setActive(spaceId, true),
})
