package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.Location;
import jakarta.persistence.*;

import java.time.ZoneId;

@Entity
@Table(name = "location")
class LocationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    String name;

    String description;

    String address;

    @Column(nullable = false)
    String timezone;

    @Column(nullable = false)
    boolean active;

    static LocationEntity fromDomain(Location l) {
        var e = new LocationEntity();
        e.id = l.id();
        e.name = l.name();
        e.description = l.description();
        e.address = l.address();
        e.timezone = l.timezone().getId();
        e.active = l.active();
        return e;
    }

    Location toDomain() {
        return new Location(id, name, description, address, ZoneId.of(timezone), active);
    }
}
