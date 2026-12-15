package com.spabila.domain.shared.error;

import java.time.Duration;

/** Demasiados intentos de acceso fallidos: la operación queda bloqueada un tiempo. */
public class TooManyAttemptsException extends RuleViolationException {

    private final Duration retryAfter;

    public TooManyAttemptsException(Duration retryAfter) {
        super("TOO_MANY_ATTEMPTS", "Demasiados intentos fallidos. Inténtalo de nuevo en " + minutes(retryAfter)
                + (minutes(retryAfter) == 1 ? " minuto" : " minutos"));
        this.retryAfter = retryAfter;
    }

    public Duration retryAfter() {
        return retryAfter;
    }

    /** Minutos que se muestran: siempre al menos uno, redondeando hacia arriba. */
    private static long minutes(Duration d) {
        return Math.max(1, (d.getSeconds() + 59) / 60);
    }
}
