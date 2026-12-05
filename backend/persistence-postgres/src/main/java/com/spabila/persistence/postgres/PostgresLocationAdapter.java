package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class PostgresLocationAdapter implements LocationPort {

    private final LocationJpaRepository jpa;

    PostgresLocationAdapter(LocationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Location> findById(long id) {
        return jpa.findById(id).map(LocationEntity::toDomain);
    }

    @Override
    public List<Location> findAll() {
        return jpa.findAllByOrderByName().stream().map(LocationEntity::toDomain).toList();
    }

    @Override
    public List<Location> findAllActive() {
        return jpa.findByActiveTrueOrderByName().stream().map(LocationEntity::toDomain).toList();
    }

    @Override
    public Location save(Location location) {
        return jpa.save(LocationEntity.fromDomain(location)).toDomain();
    }
}
