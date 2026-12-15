package com.spabila.domain.user.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginAttemptTest {

    private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

    private static LoginAttempt afterFailures(int count, Instant start) {
        LoginAttempt attempt = LoginAttempt.firstFailure("ana@correo.es", start);
        for (int i = 1; i < count; i++) {
            attempt = attempt.failedAt(start.plusSeconds(i));
        }
        return attempt;
    }

    @Test
    void elPrimerFalloNoBloquea() {
        var attempt = LoginAttempt.firstFailure("ana@correo.es", T0);
        assertEquals(1, attempt.failures());
        assertFalse(attempt.isLockedAt(T0));
        assertEquals(Duration.ZERO, attempt.remainingAt(T0));
    }

    @Test
    void elQuintoFalloSeguidoBloqueaQuinceMinutos() {
        var four = afterFailures(LoginAttempt.MAX_FAILURES - 1, T0);
        assertFalse(four.isLockedAt(T0.plusSeconds(10)));

        Instant now = T0.plusSeconds(10);
        var five = four.failedAt(now);
        assertEquals(LoginAttempt.MAX_FAILURES, five.failures());
        assertEquals(now.plus(LoginAttempt.LOCK_DURATION), five.lockedUntil());
        assertTrue(five.isLockedAt(now));
        assertEquals(LoginAttempt.LOCK_DURATION, five.remainingAt(now));
        assertTrue(five.isLockedAt(now.plus(LoginAttempt.LOCK_DURATION).minusSeconds(1)));
        assertFalse(five.isLockedAt(now.plus(LoginAttempt.LOCK_DURATION)));
    }

    @Test
    void sinFallosRecientesLaCuentaVuelveAEmpezar() {
        var old = afterFailures(LoginAttempt.MAX_FAILURES - 1, T0);
        Instant later = T0.plus(LoginAttempt.FAILURE_WINDOW).plusSeconds(60);

        var next = old.failedAt(later);

        assertEquals(1, next.failures());
        assertNull(next.lockedUntil());
    }

    @Test
    void trasTerminarElBloqueoUnNuevoFalloEmpiezaDeCero() {
        var locked = afterFailures(LoginAttempt.MAX_FAILURES, T0);
        Instant afterLock = locked.lockedUntil().plusSeconds(1);

        var next = locked.failedAt(afterLock);

        assertEquals(1, next.failures());
        assertFalse(next.isLockedAt(afterLock));
    }

    @Test
    void invarianteDelConstructor() {
        assertThrows(IllegalArgumentException.class, () -> new LoginAttempt(" ", 1, T0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new LoginAttempt("a".repeat(LoginAttempt.MAX_EMAIL_LENGTH + 1), 1, T0, null));
        assertThrows(IllegalArgumentException.class, () -> new LoginAttempt("ana@correo.es", 0, T0, null));
    }
}
