package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.port.out.ClosurePort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class PostgresClosureAdapter implements ClosurePort {

    private final ClosureJpaRepository jpa;

    PostgresClosureAdapter(ClosureJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Closure> findByLocation(long locationId) {
        return jpa.findByLocationIdOrderByStartTimeDesc(locationId).stream().map(ClosureEntity::toDomain).toList();
    }

    @Override
    public Optional<Closure> findById(long id) {
        return jpa.findById(id).map(ClosureEntity::toDomain);
    }

    @Override
    public Closure add(Closure closure) {
        return jpa.save(ClosureEntity.fromDomain(closure)).toDomain();
    }

    @Override
    public void delete(long id) {
        jpa.deleteById(id);
    }
}
