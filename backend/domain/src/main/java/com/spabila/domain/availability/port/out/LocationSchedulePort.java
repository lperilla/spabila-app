package com.spabila.domain.availability.port.out;

import com.spabila.domain.availability.model.LocationSchedule;

public interface LocationSchedulePort {

    /** @throws com.spabila.domain.shared.error.NotFoundException si el lugar no existe */
    LocationSchedule load(long locationId);
}
