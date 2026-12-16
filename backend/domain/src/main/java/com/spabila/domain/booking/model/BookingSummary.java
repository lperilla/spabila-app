package com.spabila.domain.booking.model;

import com.spabila.domain.shared.vo.TimeInterval;

/** Vista de lectura de una reserva para el administrador. */
public record BookingSummary(long id, String userEmail, String userName, String spaceName,
                             String locationName, TimeInterval interval, String reason, String color, String emoji) {
}
