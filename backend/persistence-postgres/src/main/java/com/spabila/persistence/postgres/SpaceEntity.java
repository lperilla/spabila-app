package com.spabila.persistence.postgres;

import com.spabila.domain.shared.vo.TimeSlot;
import com.spabila.domain.space.model.Space;
import jakarta.persistence.*;

@Entity
@Table(name = "space")
class SpaceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "location_id", nullable = false)
    long locationId;

    @Column(nullable = false)
    String name;

    String description;

    @Column(nullable = false)
    int capacity;

    @Column(nullable = false)
    boolean active;

    @Column(name = "min_booking_minutes", nullable = false)
    int minBookingMinutes;

    static SpaceEntity fromDomain(Space s) {
        var e = new SpaceEntity();
        e.id = s.id();
        e.locationId = s.locationId();
        e.name = s.name();
        e.description = s.description();
        e.capacity = s.capacity();
        e.active = s.active();
        e.minBookingMinutes = s.minBookingMinutes();
        return e;
    }

    Space toDomain() {
        // Las salas guardadas con una granularidad anterior (15 min) se suben al siguiente múltiplo del hueco actual.
        int slot = TimeSlot.MINUTES;
        int minimum = Math.max(slot, (minBookingMinutes + slot - 1) / slot * slot);
        return new Space(id, locationId, name, description, capacity, active, minimum);
    }
}
