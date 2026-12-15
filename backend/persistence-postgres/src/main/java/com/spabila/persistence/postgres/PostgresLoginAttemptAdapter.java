package com.spabila.persistence.postgres;

import com.spabila.domain.user.model.LoginAttempt;
import com.spabila.domain.user.port.out.LoginAttemptPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
class PostgresLoginAttemptAdapter implements LoginAttemptPort {

    private final LoginAttemptJpaRepository jpa;

    PostgresLoginAttemptAdapter(LoginAttemptJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<LoginAttempt> find(String email) {
        return jpa.findById(email).map(LoginAttemptEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(LoginAttempt attempt) {
        jpa.save(LoginAttemptEntity.fromDomain(attempt));
    }

    @Override
    @Transactional
    public void clear(String email) {
        jpa.deleteById(email);
    }

    @Override
    @Transactional
    public void deleteLastFailureBefore(Instant limit) {
        jpa.deleteLastFailureBefore(limit);
    }
}
