package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

interface SiteLogoJpaRepository extends JpaRepository<SiteLogoEntity, Short> {

    /** Sin leer la imagen. */
    @Query("select l.updatedAt from SiteLogoEntity l where l.id = :id")
    Optional<Instant> findUpdatedAtById(short id);
}
