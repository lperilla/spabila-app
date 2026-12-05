package com.spabila.domain.booking.model;

import com.spabila.domain.shared.vo.TimeInterval;

/**
 * Una reserva tal y como la ve quien consulta el calendario. Todos ven el tramo y el nombre de quien reservó
 * (nunca su correo); {@code bookingId} y {@code reason} son null salvo que el lector pueda gestionarla
 * (es suya o es admin).
 */
public record CalendarEntry(Long bookingId, long spaceId, TimeInterval interval, boolean manageable,
                            String bookedBy, String reason, boolean recurring) {
}
