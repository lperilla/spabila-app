package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.OpeningHoursPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
class PostgresOpeningHoursAdapter implements OpeningHoursPort {

    private final OpeningHourJpaRepository jpa;

    PostgresOpeningHoursAdapter(OpeningHourJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<OpeningSlot> find(long locationId) {
        return jpa.findByLocationId(locationId).stream().map(OpeningHourEntity::toDomain).toList();
    }

    @Override
    public Map<Long, List<OpeningSlot>> findAll() {
        return jpa.findAll().stream().collect(Collectors.groupingBy(
                e -> e.locationId, Collectors.mapping(OpeningHourEntity::toDomain, Collectors.toList())));
    }

    @Override
    @Transactional
    public void replace(long locationId, List<OpeningSlot> slots) {
        jpa.deleteByLocationId(locationId);
        jpa.flush(); // el DELETE debe ejecutarse antes de los INSERT
        jpa.saveAll(slots.stream().map(s -> OpeningHourEntity.fromDomain(locationId, s)).toList());
    }
}
