package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.time.Instant;
import java.util.Set;

/**
 * Filtros de la búsqueda de reservas propias. {@code spaceIds} vacío = cualquier sala. {@code from} (incluido) y
 * {@code to} (excluido) acotan el <b>inicio</b> de la reserva y pueden faltar. {@code recurring} null = series y
 * sueltas. {@code text} busca en el motivo, sin distinguir mayúsculas.
 */
public record BookingSearchCriteria(Set<Long> spaceIds, Instant from, Instant to, BookingStatusFilter status,
                                    Boolean recurring, String text, boolean newestFirst, int page, int size) {

    public static final int MAX_SIZE = 50;
    private static final int MAX_TEXT = 100;

    public BookingSearchCriteria {
        spaceIds = spaceIds == null ? Set.of() : Set.copyOf(spaceIds);
        status = status == null ? BookingStatusFilter.UPCOMING : status;
        text = text == null || text.isBlank() ? null : text.strip();
        if (page < 0) {
            throw new RuleViolationException("INVALID_SEARCH", "La página no puede ser negativa");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new RuleViolationException("INVALID_SEARCH", "El tamaño de página debe estar entre 1 y " + MAX_SIZE);
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw new RuleViolationException("INVALID_SEARCH", "La fecha inicial debe ser anterior a la final");
        }
        if (text != null && text.length() > MAX_TEXT) {
            throw new RuleViolationException("INVALID_SEARCH", "El texto buscado es demasiado largo");
        }
    }

    /** Mismos filtros limitados a unas salas concretas. */
    public BookingSearchCriteria withSpaceIds(Set<Long> ids) {
        return new BookingSearchCriteria(ids, from, to, status, recurring, text, newestFirst, page, size);
    }
}
