package com.spabila.domain.booking.model;

/** Sala en la que el usuario tiene reservas que cumplen unos filtros, con su lugar para agruparlas. */
public record MyBookingSpace(long spaceId, String spaceName, long locationId, String locationName) {
}
