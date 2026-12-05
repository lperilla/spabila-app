package com.spabila.persistence.postgres;

import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
class PostgresSpaceAdapter implements SpacePort {

    private final SpaceJpaRepository jpa;

    PostgresSpaceAdapter(SpaceJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Space> findById(long id) {
        return jpa.findById(id).map(SpaceEntity::toDomain);
    }

    @Override
    public List<Space> findAll() {
        return jpa.findAllByOrderByName().stream().map(SpaceEntity::toDomain).toList();
    }

    @Override
    public List<Space> findAllActive() {
        return jpa.findByActiveTrueOrderByName().stream().map(SpaceEntity::toDomain).toList();
    }

    @Override
    public List<Space> findAllByIds(Collection<Long> ids) {
        return jpa.findAllById(ids).stream().map(SpaceEntity::toDomain).toList();
    }

    @Override
    public Space save(Space space) {
        return jpa.save(SpaceEntity.fromDomain(space)).toDomain();
    }
}
