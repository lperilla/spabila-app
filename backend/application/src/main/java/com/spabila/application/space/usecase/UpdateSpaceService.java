package com.spabila.application.space.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.command.UpdateSpaceCommand;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.in.UpdateSpaceUseCase;
import com.spabila.domain.space.port.out.SpacePort;

public class UpdateSpaceService implements UpdateSpaceUseCase {

    private final SpacePort spaces;

    public UpdateSpaceService(SpacePort spaces) {
        this.spaces = spaces;
    }

    @Override
    public Space execute(UpdateSpaceCommand command) {
        Space current = spaces.findById(command.id())
                .orElseThrow(() -> new NotFoundException("Space", command.id()));
        return spaces.save(current.withDetails(command.name(), command.description(),
                command.capacity(), command.minBookingMinutes()));
    }
}
