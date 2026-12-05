package com.spabila.application.location.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.in.GetOpeningHoursUseCase;

import java.util.List;

public class GetOpeningHoursService implements GetOpeningHoursUseCase {

    private final LocationSchedulePort schedules;

    public GetOpeningHoursService(LocationSchedulePort schedules) {
        this.schedules = schedules;
    }

    @Override
    public List<OpeningSlot> execute(long locationId) {
        return schedules.load(locationId).slots();
    }
}
