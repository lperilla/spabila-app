package com.spabila.domain.booking.model;

import com.spabila.domain.shared.vo.TimeInterval;

/**
 * Una reserva tal y como la ve quien consulta el calendario. Todos ven el tramo, el nombre de quien reservó
 * (nunca su correo), el motivo y la personalización (color y emoji, opcionales); {@code bookingId} es null salvo
 * que el lector pueda gestionarla (es suya o es admin).
 */
public record CalendarEntry(Long bookingId, long spaceId, TimeInterval interval, boolean manageable,
                            String bookedBy, String reason, boolean recurring, String color, String emoji) {
}
