package com.spabila.domain.notification.model;

import java.time.Instant;

/**
 * Un evento de calendario. {@code uid} es estable (el mismo para una reserva siempre) y {@code sequence} crece con
 * cada cambio: así Gmail, Outlook o Apple saben qué evento actualizar o borrar.
 */
public record CalendarEvent(String uid, int sequence, Instant start, Instant end,
                            String summary, String location, String description) {

    public CalendarEvent {
        if (uid == null || uid.isBlank()) {
            throw new IllegalArgumentException("El evento necesita un identificador");
        }
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("El evento necesita un inicio y un final válidos");
        }
    }
}
