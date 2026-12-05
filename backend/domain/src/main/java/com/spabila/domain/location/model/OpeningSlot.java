package com.spabila.domain.location.model;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Tramo de apertura de un día de la semana, en hora local del lugar. No cruza la medianoche. */
public record OpeningSlot(DayOfWeek day, LocalTime open, LocalTime close) {

    public OpeningSlot {
        if (day == null || open == null || close == null) {
            throw new IllegalArgumentException("Día, apertura y cierre son obligatorios");
        }
        if (!close.isAfter(open)) {
            throw new IllegalArgumentException("La hora de cierre debe ser posterior a la de apertura");
        }
    }
}
