package com.spabila.persistence.postgres;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.ZoneId;

@Repository
class PostgresLocationScheduleAdapter implements LocationSchedulePort {

    private final LocationJpaRepository locations;
    private final OpeningHourJpaRepository hours;
    private final ClosureJpaRepository closures;
    private final Clock clock;

    PostgresLocationScheduleAdapter(LocationJpaRepository locations, OpeningHourJpaRepository hours,
                                       ClosureJpaRepository closures, Clock clock) {
        this.locations = locations;
        this.hours = hours;
        this.closures = closures;
        this.clock = clock;
    }

    @Override
    public LocationSchedule load(long locationId) {
        LocationEntity location = locations.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location", locationId));
        var slots = hours.findByLocationId(locationId).stream().map(OpeningHourEntity::toDomain).toList();
        // Los cierres ya terminados no pueden afectar a ninguna reserva futura.
        var activeClosures = closures.findByLocationIdAndEndTimeAfter(locationId, clock.instant()).stream()
                .map(c -> new TimeInterval(c.startTime, c.endTime)).toList();
        return new LocationSchedule(ZoneId.of(location.timezone), slots, activeClosures);
    }
}
