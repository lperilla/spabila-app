package com.spabila.domain.booking.command;

import com.spabila.domain.booking.model.EditScope;

import java.time.Instant;

/**
 * Modifica la reserva {@code bookingId} (a los valores indicados) y, según {@code scope}, las demás de su serie. Para el
 * resto de ocurrencias solo se aplican los campos que cambian respecto a la reserva seleccionada: el desplazamiento de
 * día, la hora de inicio, la duración, la sala, el motivo, el color y el emoji. {@code color} y {@code emoji} nulos los
 * quitan, igual que en {@link UpdateBookingCommand}.
 */
public record UpdateBookingSeriesCommand(long actorId, long bookingId, EditScope scope, long spaceId, Instant start,
                                         Instant end, String reason, String color, String emoji) {
}
