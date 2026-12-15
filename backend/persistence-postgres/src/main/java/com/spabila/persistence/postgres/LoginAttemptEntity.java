package com.spabila.persistence.postgres;

import com.spabila.domain.user.model.LoginAttempt;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "login_attempt")
class LoginAttemptEntity {

    @Id
    @Column(nullable = false)
    String email;

    @Column(nullable = false)
    int failures;

    @Column(name = "last_failure_at", nullable = false)
    Instant lastFailureAt;

    @Column(name = "locked_until")
    Instant lockedUntil;

    static LoginAttemptEntity fromDomain(LoginAttempt attempt) {
        var entity = new LoginAttemptEntity();
        entity.email = attempt.email();
        entity.failures = attempt.failures();
        entity.lastFailureAt = attempt.lastFailureAt();
        entity.lockedUntil = attempt.lockedUntil();
        return entity;
    }

    LoginAttempt toDomain() {
        return new LoginAttempt(email, failures, lastFailureAt, lockedUntil);
    }
}
