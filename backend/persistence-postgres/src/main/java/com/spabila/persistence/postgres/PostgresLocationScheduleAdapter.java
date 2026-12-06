package com.spabila.persistence.postgres;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

@Repository
class PostgresLocationScheduleAdapter implements LocationSchedulePort {

    private final LocationJpaRepository locations;
    private final OpeningHourJpaRepository hours;
    private final ClosureJpaRepository closures;
    private final RecurringClosureJpaRepository recurringClosures;
    private final Clock clock;

    PostgresLocationScheduleAdapter(LocationJpaRepository locations, OpeningHourJpaRepository hours,
                                       ClosureJpaRepository closures,
                                    RecurringClosureJpaRepository recurringClosures, Clock clock) {
        this.locations = locations;
        this.hours = hours;
        this.closures = closures;
        this.recurringClosures = recurringClosures;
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
        ZoneId zone = ZoneId.of(location.timezone);
        LocalDate today = clock.instant().atZone(zone).toLocalDate();
        var activeRecurring = recurringClosures.findByLocationIdOrderByIdDesc(locationId).stream()
                .map(RecurringClosureEntity::toDomain).filter(c -> !c.endedBefore(today)).toList();
        return new LocationSchedule(zone, slots, activeClosures, activeRecurring);
    }
}
