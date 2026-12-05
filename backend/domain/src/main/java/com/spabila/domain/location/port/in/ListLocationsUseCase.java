package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.Location;

import java.util.List;

public interface ListLocationsUseCase {

    /** Todos los lugares, activos o no. */
    List<Location> execute();
}
