package com.spabila.domain.shared.vo;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Intervalo semiabierto [start, end): dos intervalos consecutivos no se solapan. */
public record TimeInterval(Instant start, Instant end) {

    public TimeInterval {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("end must be after start");
        }
    }

    public boolean overlaps(TimeInterval other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public Duration duration() {
        return Duration.between(start, end);
    }
}
