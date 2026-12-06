package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface RecurringClosureJpaRepository extends JpaRepository<RecurringClosureEntity, Long> {

    List<RecurringClosureEntity> findByLocationIdOrderByIdDesc(long locationId);
}
