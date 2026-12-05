package com.spabila.application.location.usecase;

import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.in.ListLocationsUseCase;
import com.spabila.domain.location.port.out.LocationPort;

import java.util.List;

public class ListLocationsService implements ListLocationsUseCase {

    private final LocationPort locations;

    public ListLocationsService(LocationPort locations) {
        this.locations = locations;
    }

    @Override
    public List<Location> execute() {
        return locations.findAll();
    }
}
