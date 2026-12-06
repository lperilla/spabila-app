package com.spabila.application.location.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.location.port.in.ListRecurringClosuresUseCase;
import com.spabila.domain.location.port.out.RecurringClosurePort;

import java.time.Clock;
import java.util.List;

public class ListRecurringClosuresService implements ListRecurringClosuresUseCase {

    private final LocationSchedulePort schedules;
    private final RecurringClosurePort closures;
    private final Clock clock;

    public ListRecurringClosuresService(LocationSchedulePort schedules, RecurringClosurePort closures, Clock clock) {
        this.schedules = schedules;
        this.closures = closures;
        this.clock = clock;
    }

    @Override
    public List<RecurringClosure> execute(long locationId) {
        var today = clock.instant().atZone(schedules.load(locationId).zone()).toLocalDate(); // NotFound si no existe
        return closures.findByLocation(locationId).stream().filter(c -> !c.endedBefore(today)).toList();
    }
}
