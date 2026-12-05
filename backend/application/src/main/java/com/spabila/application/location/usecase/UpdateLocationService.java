package com.spabila.application.location.usecase;

import com.spabila.domain.location.command.UpdateLocationCommand;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.in.UpdateLocationUseCase;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.NotFoundException;

public class UpdateLocationService implements UpdateLocationUseCase {

    private final LocationPort locations;

    public UpdateLocationService(LocationPort locations) {
        this.locations = locations;
    }

    @Override
    public Location execute(UpdateLocationCommand command) {
        Location current = locations.findById(command.id())
                .orElseThrow(() -> new NotFoundException("Location", command.id()));
        return locations.save(current.withDetails(command.name(), command.description(), command.address(),
                Location.parseZone(command.timezone())));
    }
}
