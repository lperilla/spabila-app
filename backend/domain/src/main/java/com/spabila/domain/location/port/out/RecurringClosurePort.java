package com.spabila.domain.location.port.out;

import com.spabila.domain.location.model.RecurringClosure;

import java.util.List;
import java.util.Optional;

public interface RecurringClosurePort {

    List<RecurringClosure> findByLocation(long locationId);

    Optional<RecurringClosure> findById(long id);

    RecurringClosure add(RecurringClosure closure);

    void delete(long id);
}
