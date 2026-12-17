package com.spabila.domain.shared.vo;

import java.time.Instant;

/**
 * Rejilla de los huecos de reserva: única fuente de la granularidad (inicio, fin y duración mínima).
 * Debe coincidir con {@code SLOT_MINUTES} de {@code domain/shared/time.ts} en el frontend.
 */
public final class TimeSlot {

    public static final int MINUTES = 30;
    public static final long SECONDS = MINUTES * 60L;

    private TimeSlot() {
    }

    // Los desfases horarios reales son múltiplos de 30 min, así que alinear en UTC equivale a alinear en local.
    public static boolean isAligned(Instant instant) {
        return instant.getEpochSecond() % SECONDS == 0 && instant.getNano() == 0;
    }

    /** Siguiente instante alineado, o el mismo si ya lo está. */
    public static Instant roundUp(Instant instant) {
        long seconds = instant.getEpochSecond() + (instant.getNano() > 0 ? 1 : 0);
        return Instant.ofEpochSecond((seconds + SECONDS - 1) / SECONDS * SECONDS);
    }
}
