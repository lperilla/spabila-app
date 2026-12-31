package com.spabila.domain.booking.command;

import com.spabila.domain.booking.model.BookingSearchCriteria;

/** Búsqueda de reservas de cualquier persona. {@code locationId} (opcional) restringe a las salas de ese lugar. */
public record SearchBookingsQuery(Long locationId, BookingSearchCriteria criteria) {
}
