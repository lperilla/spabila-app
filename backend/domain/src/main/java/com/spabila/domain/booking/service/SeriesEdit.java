package com.spabila.domain.booking.service;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.shared.vo.TimeInterval;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Diferencia entre la reserva seleccionada antes y después de editarla, para trasladarla a otras ocurrencias de su
 * serie sin pisar lo que el usuario no ha tocado: el desplazamiento de día, la hora local de inicio, la duración, la
 * sala, el motivo, el color y el emoji solo se aplican si han cambiado. Las fechas se calculan en la zona del lugar,
 * así que un cambio de hora (DST) entre ocurrencias conserva la hora local.
 */
public final class SeriesEdit {

    private final long dayShift;
    private final LocalTime newTime;
    private final Duration newDuration;
    private final Long newSpaceId;
    private final boolean reasonChanged;
    private final String newReason;
    private final boolean colorChanged;
    private final String newColor;
    private final boolean emojiChanged;
    private final String newEmoji;

    public SeriesEdit(Booking original, long spaceId, TimeInterval interval, String reason, String color, String emoji,
                      ZoneId zone) {
        var before = original.interval().start().atZone(zone);
        var after = interval.start().atZone(zone);
        this.dayShift = ChronoUnit.DAYS.between(before.toLocalDate(), after.toLocalDate());
        this.newTime = after.toLocalTime().equals(before.toLocalTime()) ? null : after.toLocalTime();
        this.newDuration = interval.duration().equals(original.interval().duration()) ? null : interval.duration();
        this.newSpaceId = spaceId == original.spaceId() ? null : spaceId;
        this.reasonChanged = !Objects.equals(blankToNull(reason), blankToNull(original.reason()));
        this.newReason = reason;
        var probe = new Booking(null, 0, 0, interval, original.status(), null, null, color, emoji);
        this.colorChanged = !Objects.equals(probe.color(), original.color());
        this.newColor = color;
        this.emojiChanged = !Objects.equals(probe.emoji(), original.emoji());
        this.newEmoji = emoji;
    }

    /** Días que se mueve cada ocurrencia (negativo = hacia atrás). 0 si la fecha no cambia. */
    public long dayShift() {
        return dayShift;
    }

    public boolean movesForward() {
        return dayShift >= 0;
    }

    /** La ocurrencia {@code target} tal como quedaría; la validez del resultado la comprueba quien la use. */
    public Booking applyTo(Booking target, ZoneId zone, Instant now) {
        return applyOnDate(target, target.interval().start().atZone(zone).toLocalDate().plusDays(dayShift), zone, now);
    }

    /** Como {@link #applyTo}, pero la ocurrencia queda en {@code date} (el desplazamiento de día lo decide el patrón). */
    public Booking applyOnDate(Booking target, LocalDate date, ZoneId zone, Instant now) {
        var start = target.interval().start().atZone(zone);
        LocalTime time = newTime != null ? newTime : start.toLocalTime();
        Duration duration = newDuration != null ? newDuration : target.interval().duration();
        Instant from = date.atTime(time).atZone(zone).toInstant();
        return target.reschedule(
                newSpaceId != null ? newSpaceId : target.spaceId(),
                new TimeInterval(from, from.plus(duration)),
                reasonChanged ? newReason : target.reason(),
                colorChanged ? newColor : target.color(),
                emojiChanged ? newEmoji : target.emoji(),
                now);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
