package com.spabila.application.location.usecase;

import com.spabila.domain.location.command.CreateLocationCommand;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.in.CreateLocationUseCase;
import com.spabila.domain.location.port.out.LocationPort;

public class CreateLocationService implements CreateLocationUseCase {

    private final LocationPort locations;

    public CreateLocationService(LocationPort locations) {
        this.locations = locations;
    }

    @Override
    public Location execute(CreateLocationCommand command) {
        return locations.save(new Location(null, command.name(), command.description(), command.address(),
                Location.parseZone(command.timezone()), true));
    }
}
