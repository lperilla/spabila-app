package com.spabila.domain.location.port.out;

import com.spabila.domain.location.model.Closure;

import java.util.List;
import java.util.Optional;

public interface ClosurePort {

    List<Closure> findByLocation(long locationId);

    Optional<Closure> findById(long id);

    Closure add(Closure closure);

    void delete(long id);
}
