package com.spabila.application.location.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.port.in.ListClosuresUseCase;
import com.spabila.domain.location.port.out.ClosurePort;

import java.util.List;

public class ListClosuresService implements ListClosuresUseCase {

    private final LocationSchedulePort schedules;
    private final ClosurePort closures;

    public ListClosuresService(LocationSchedulePort schedules, ClosurePort closures) {
        this.schedules = schedules;
        this.closures = closures;
    }

    @Override
    public List<Closure> execute(long locationId) {
        schedules.load(locationId); // falla con NotFound si el lugar no existe
        return closures.findByLocation(locationId);
    }
}
