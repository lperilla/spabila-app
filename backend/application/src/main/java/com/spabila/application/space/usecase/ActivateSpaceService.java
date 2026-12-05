package com.spabila.application.space.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.in.ActivateSpaceUseCase;
import com.spabila.domain.space.port.out.SpacePort;

public class ActivateSpaceService implements ActivateSpaceUseCase {

    private final SpacePort spaces;

    public ActivateSpaceService(SpacePort spaces) {
        this.spaces = spaces;
    }

    @Override
    public Space execute(long spaceId) {
        Space space = spaces.findById(spaceId).orElseThrow(() -> new NotFoundException("Space", spaceId));
        return spaces.save(space.withActive(true));
    }
}
