package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.location.port.out.RecurringClosurePort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class PostgresRecurringClosureAdapter implements RecurringClosurePort {

    private final RecurringClosureJpaRepository jpa;

    PostgresRecurringClosureAdapter(RecurringClosureJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<RecurringClosure> findByLocation(long locationId) {
        return jpa.findByLocationIdOrderByIdDesc(locationId).stream().map(RecurringClosureEntity::toDomain).toList();
    }

    @Override
    public Optional<RecurringClosure> findById(long id) {
        return jpa.findById(id).map(RecurringClosureEntity::toDomain);
    }

    @Override
    public RecurringClosure add(RecurringClosure closure) {
        return jpa.save(RecurringClosureEntity.fromDomain(closure)).toDomain();
    }

    @Override
    public void delete(long id) {
        jpa.deleteById(id);
    }
}
