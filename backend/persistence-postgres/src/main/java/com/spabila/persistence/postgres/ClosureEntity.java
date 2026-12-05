package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.Closure;
import com.spabila.domain.shared.vo.TimeInterval;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "location_closure")
class ClosureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "location_id", nullable = false)
    long locationId;

    @Column(name = "start_time", nullable = false)
    Instant startTime;

    @Column(name = "end_time", nullable = false)
    Instant endTime;

    String reason;

    static ClosureEntity fromDomain(Closure c) {
        var e = new ClosureEntity();
        e.id = c.id();
        e.locationId = c.locationId();
        e.startTime = c.interval().start();
        e.endTime = c.interval().end();
        e.reason = c.reason();
        return e;
    }

    Closure toDomain() {
        return new Closure(id, locationId, new TimeInterval(startTime, endTime), reason);
    }
}
