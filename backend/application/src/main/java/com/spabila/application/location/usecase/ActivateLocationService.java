package com.spabila.application.location.usecase;

import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.in.ActivateLocationUseCase;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.NotFoundException;

public class ActivateLocationService implements ActivateLocationUseCase {

    private final LocationPort locations;

    public ActivateLocationService(LocationPort locations) {
        this.locations = locations;
    }

    @Override
    public Location execute(long locationId) {
        Location location = locations.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location", locationId));
        return locations.save(location.withActive(true));
    }
}
