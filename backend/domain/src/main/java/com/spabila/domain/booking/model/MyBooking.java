package com.spabila.domain.booking.model;

import com.spabila.domain.shared.vo.TimeInterval;

import java.time.ZoneId;

/** Vista de lectura de una reserva propia, con lo necesario para mostrarla en la hora del lugar. */
public record MyBooking(long id, long spaceId, String spaceName, long locationId, String locationName,
                        ZoneId timezone, TimeInterval interval, String reason, boolean recurring,
                        BookingStatus status, String color, String emoji) {
}
