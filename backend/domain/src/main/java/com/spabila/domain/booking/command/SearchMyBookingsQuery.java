package com.spabila.domain.booking.command;

import com.spabila.domain.booking.model.BookingSearchCriteria;

/** {@code locationId} (opcional) restringe la búsqueda a las salas de ese lugar. */
public record SearchMyBookingsQuery(long userId, Long locationId, BookingSearchCriteria criteria) {
}
