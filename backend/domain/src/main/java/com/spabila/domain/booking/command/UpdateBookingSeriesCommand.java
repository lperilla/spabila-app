package com.spabila.domain.booking.command;

import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.EditScope;
import com.spabila.domain.booking.model.RecurrencePattern;

import java.time.Instant;

/**
 * Modifica la reserva {@code bookingId} (a los valores indicados) y, según {@code scope}, las demás de su serie. Para el
 * resto de ocurrencias solo se aplican los campos que cambian respecto a la reserva seleccionada: el desplazamiento de
 * día, la hora de inicio, la duración, la sala, el motivo, el color y el emoji. {@code color} y {@code emoji} nulos los
 * quitan, igual que en {@link UpdateBookingCommand}.
 *
 * <p>{@code pattern} (opcional, solo con THIS_AND_FOLLOWING) redefine los días, la periodicidad y el final de la serie a
 * partir de la reserva seleccionada: se crean las fechas nuevas y se cancelan las que ya no están. {@code conflictPolicy}
 * (null = FAIL) dice qué hacer con las fechas en conflicto.
 */
public record UpdateBookingSeriesCommand(long actorId, long bookingId, EditScope scope, long spaceId, Instant start,
                                         Instant end, String reason, String color, String emoji,
                                         RecurrencePattern pattern, ConflictPolicy conflictPolicy) {

    /** Sin cambio de patrón y con la política por defecto (todo o nada). */
    public UpdateBookingSeriesCommand(long actorId, long bookingId, EditScope scope, long spaceId, Instant start,
                                      Instant end, String reason, String color, String emoji) {
        this(actorId, bookingId, scope, spaceId, start, end, reason, color, emoji, null, null);
    }
}
