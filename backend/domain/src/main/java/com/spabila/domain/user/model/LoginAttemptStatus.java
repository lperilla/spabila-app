package com.spabila.domain.user.model;

import java.time.Instant;

/** Vista de un registro de intentos fallidos para quien administra: con el bloqueo ya evaluado a una hora. */
public record LoginAttemptStatus(String email, int failures, Instant lastFailureAt, Instant lockedUntil,
                                 boolean locked) {

    public static LoginAttemptStatus of(LoginAttempt attempt, Instant now) {
        return new LoginAttemptStatus(attempt.email(), attempt.failures(), attempt.lastFailureAt(),
                attempt.lockedUntil(), attempt.isLockedAt(now));
    }
}
