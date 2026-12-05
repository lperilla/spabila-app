package com.spabila.domain.location.port.out;

import com.spabila.domain.location.model.Location;

import java.util.List;
import java.util.Optional;

public interface LocationPort {

    Optional<Location> findById(long id);

    List<Location> findAll();

    List<Location> findAllActive();

    /** Crea (id null) o actualiza. */
    Location save(Location location);
}
