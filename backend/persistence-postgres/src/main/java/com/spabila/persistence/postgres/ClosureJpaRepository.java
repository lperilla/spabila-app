package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

interface ClosureJpaRepository extends JpaRepository<ClosureEntity, Long> {

    List<ClosureEntity> findByLocationIdOrderByStartTimeDesc(long locationId);

    List<ClosureEntity> findByLocationIdAndEndTimeAfter(long locationId, Instant from);
}
