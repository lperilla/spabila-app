package com.spabila.domain.user.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Intentos de acceso fallidos seguidos de un correo. Tras {@link #MAX_FAILURES} fallos dentro de
 * {@link #FAILURE_WINDOW} el acceso queda bloqueado {@link #LOCK_DURATION}. Se lleva por correo, exista o no la
 * cuenta, para que el bloqueo no delate qué cuentas hay. Inmutable: cada fallo devuelve un objeto nuevo.
 */
public record LoginAttempt(String email, int failures, Instant lastFailureAt, Instant lockedUntil) {

    public static final int MAX_FAILURES = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    public static final Duration FAILURE_WINDOW = Duration.ofMinutes(15);
    /** Los registros más antiguos que esto se purgan: no se guardan correos más tiempo del necesario. */
    public static final Duration RETENTION = Duration.ofDays(1);
    /** Longitud máxima de un correo (la de {@code app_user.email}); un correo más largo no se registra. */
    public static final int MAX_EMAIL_LENGTH = 255;

    public LoginAttempt {
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(lastFailureAt, "lastFailureAt");
        if (email.isBlank() || email.length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException("Correo no válido para registrar el intento");
        }
        if (failures < 1) {
            throw new IllegalArgumentException("Un intento fallido registra al menos un fallo");
        }
    }

    public static LoginAttempt firstFailure(String email, Instant now) {
        return new LoginAttempt(email, 1, now, null);
    }

    /** Si el acceso sigue bloqueado en ese instante. */
    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** Tiempo que falta para poder volver a intentarlo (cero si no está bloqueado). */
    public Duration remainingAt(Instant now) {
        return isLockedAt(now) ? Duration.between(now, lockedUntil) : Duration.ZERO;
    }

    /**
     * Registra un fallo más. La cuenta de fallos empieza de cero si el último fue hace más de
     * {@link #FAILURE_WINDOW} o si el bloqueo anterior ya terminó.
     */
    public LoginAttempt failedAt(Instant now) {
        boolean lockEnded = lockedUntil != null && !now.isBefore(lockedUntil);
        boolean stale = now.isAfter(lastFailureAt.plus(FAILURE_WINDOW));
        int next = lockEnded || stale ? 1 : failures + 1;
        Instant lock = next >= MAX_FAILURES ? now.plus(LOCK_DURATION) : null;
        return new LoginAttempt(email, next, now, lock);
    }
}
