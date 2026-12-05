import type { CreateSpaceUseCase } from '@/domain/space/port/in/CreateSpaceUseCase'
import type { SpacePort } from '@/domain/space/port/out/SpacePort'

export const createSpaceUseCase = (spaces: SpacePort): CreateSpaceUseCase => ({
  execute: (command) => spaces.create(command),
})
