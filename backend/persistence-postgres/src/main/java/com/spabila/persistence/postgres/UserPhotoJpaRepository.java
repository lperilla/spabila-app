package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

interface UserPhotoJpaRepository extends JpaRepository<UserPhotoEntity, Long> {

    /** Sin leer la imagen. */
    @Query("select p.updatedAt from UserPhotoEntity p where p.userId = :userId")
    Optional<Instant> findUpdatedAtByUserId(long userId);
}
