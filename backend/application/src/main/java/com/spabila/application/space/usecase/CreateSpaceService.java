package com.spabila.application.space.usecase;

import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.command.CreateSpaceCommand;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.in.CreateSpaceUseCase;
import com.spabila.domain.space.port.out.SpacePort;

public class CreateSpaceService implements CreateSpaceUseCase {

    private final SpacePort spaces;
    private final LocationPort locations;

    public CreateSpaceService(SpacePort spaces, LocationPort locations) {
        this.spaces = spaces;
        this.locations = locations;
    }

    @Override
    public Space execute(CreateSpaceCommand command) {
        locations.findById(command.locationId())
                .orElseThrow(() -> new NotFoundException("Location", command.locationId()));
        return spaces.save(new Space(null, command.locationId(), command.name(), command.description(),
                command.capacity(), true, command.minBookingMinutes()));
    }
}
