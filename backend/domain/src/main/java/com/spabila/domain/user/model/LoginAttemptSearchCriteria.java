package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.time.Instant;
import java.util.Locale;

/**
 * Filtros, orden y página de la búsqueda de intentos de acceso fallidos. {@code email} es una coincidencia exacta
 * (para actuar sobre un solo correo) y {@code text} busca dentro del correo sin distinguir mayúsculas.
 * {@code from} (incluido) y {@code to} (excluido) acotan el último fallo. Para borrar en bloque se ignoran
 * {@code page} y {@code size}.
 */
public record LoginAttemptSearchCriteria(String email, String text, LockFilter lock, Integer minFailures,
                                         Instant from, Instant to, SortField sortBy, boolean descending,
                                         int page, int size) {

    public static final int MAX_SIZE = 100;
    private static final int MAX_TEXT = 100;

    public enum LockFilter { ALL, LOCKED, NOT_LOCKED }

    public enum SortField { EMAIL, FAILURES, LAST_FAILURE, LOCKED_UNTIL }

    public LoginAttemptSearchCriteria {
        email = email == null || email.isBlank() ? null : email.strip().toLowerCase(Locale.ROOT);
        text = text == null || text.isBlank() ? null : text.strip().toLowerCase(Locale.ROOT);
        lock = lock == null ? LockFilter.ALL : lock;
        sortBy = sortBy == null ? SortField.LAST_FAILURE : sortBy;
        if (page < 0) {
            throw new RuleViolationException("INVALID_SEARCH", "La página no puede ser negativa");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new RuleViolationException("INVALID_SEARCH", "El tamaño de página debe estar entre 1 y " + MAX_SIZE);
        }
        if (minFailures != null && minFailures < 1) {
            throw new RuleViolationException("INVALID_SEARCH", "El mínimo de fallos debe ser al menos 1");
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw new RuleViolationException("INVALID_SEARCH", "La fecha inicial debe ser anterior a la final");
        }
        if ((text != null && text.length() > MAX_TEXT) || (email != null && email.length() > LoginAttempt.MAX_EMAIL_LENGTH)) {
            throw new RuleViolationException("INVALID_SEARCH", "El texto buscado es demasiado largo");
        }
    }

    /** Todos los registros, de la más reciente a la más antigua. */
    public static LoginAttemptSearchCriteria everything() {
        return new LoginAttemptSearchCriteria(null, null, null, null, null, null, null, true, 0, MAX_SIZE);
    }
}
