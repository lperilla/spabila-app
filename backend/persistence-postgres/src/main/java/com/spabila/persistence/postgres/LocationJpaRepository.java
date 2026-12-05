package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface LocationJpaRepository extends JpaRepository<LocationEntity, Long> {

    List<LocationEntity> findAllByOrderByName();

    List<LocationEntity> findByActiveTrueOrderByName();
}
