package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface OpeningHourJpaRepository extends JpaRepository<OpeningHourEntity, Long> {

    List<OpeningHourEntity> findByLocationId(long locationId);

    void deleteByLocationId(long locationId);
}
