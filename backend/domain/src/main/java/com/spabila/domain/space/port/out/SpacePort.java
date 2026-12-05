package com.spabila.domain.space.port.out;

import com.spabila.domain.space.model.Space;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SpacePort {

    Optional<Space> findById(long id);

    List<Space> findAll();

    List<Space> findAllActive();

    List<Space> findAllByIds(Collection<Long> ids);

    /** Crea (id null) o actualiza. */
    Space save(Space space);
}
