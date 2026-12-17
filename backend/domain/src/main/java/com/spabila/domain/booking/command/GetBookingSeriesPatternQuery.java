package com.spabila.domain.booking.command;

/** Pide el patrón de la serie de una reserva, a partir de ella (para precargar el formulario de edición). */
public record GetBookingSeriesPatternQuery(long actorId, long bookingId) {
}
