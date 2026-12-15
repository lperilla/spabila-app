package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

interface LoginAttemptJpaRepository
        extends JpaRepository<LoginAttemptEntity, String>, JpaSpecificationExecutor<LoginAttemptEntity> {

    @Modifying
    @Query("delete from LoginAttemptEntity a where a.lastFailureAt < :limit")
    int deleteLastFailureBefore(Instant limit);
}
