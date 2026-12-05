package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface SpaceJpaRepository extends JpaRepository<SpaceEntity, Long> {

    List<SpaceEntity> findAllByOrderByName();

    List<SpaceEntity> findByActiveTrueOrderByName();
}
