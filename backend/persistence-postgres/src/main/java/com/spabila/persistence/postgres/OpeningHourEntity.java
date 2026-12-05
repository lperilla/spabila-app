package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.OpeningSlot;
import jakarta.persistence.*;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Entity
@Table(name = "location_opening_hours")
class OpeningHourEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "location_id", nullable = false)
    long locationId;

    @Column(name = "day_of_week", nullable = false)
    short dayOfWeek;

    @Column(name = "open_time", nullable = false)
    LocalTime openTime;

    @Column(name = "close_time", nullable = false)
    LocalTime closeTime;

    static OpeningHourEntity fromDomain(long locationId, OpeningSlot slot) {
        var e = new OpeningHourEntity();
        e.locationId = locationId;
        e.dayOfWeek = (short) slot.day().getValue();
        e.openTime = slot.open();
        e.closeTime = slot.close();
        return e;
    }

    OpeningSlot toDomain() {
        return new OpeningSlot(DayOfWeek.of(dayOfWeek), openTime, closeTime);
    }
}
