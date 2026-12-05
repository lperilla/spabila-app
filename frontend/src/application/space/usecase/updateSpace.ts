import type { UpdateSpaceUseCase } from '@/domain/space/port/in/UpdateSpaceUseCase'
import type { SpacePort } from '@/domain/space/port/out/SpacePort'

export const updateSpaceUseCase = (spaces: SpacePort): UpdateSpaceUseCase => ({
  execute: (command) => spaces.update(command),
})
