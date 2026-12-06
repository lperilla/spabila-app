package com.spabila.domain.location.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecurringClosureTest {

    // 2027-01-09 es sábado, 2027-01-10 domingo, 2027-01-11 lunes.
    private static final LocalDate SATURDAY = LocalDate.parse("2027-01-09");
    private static final LocalDate SUNDAY = LocalDate.parse("2027-01-10");
    private static final LocalDate MONDAY = LocalDate.parse("2027-01-11");

    private static RecurringClosure weekend(LocalDate from, LocalDate until) {
        return new RecurringClosure(null, 1L, Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                LocalTime.of(13, 30), LocalTime.of(15, 30), from, until, "Comida");
    }

    @Test
    void seAplicaSoloEnLosDiasElegidos() {
        var c = weekend(null, null);

        assertTrue(c.appliesOn(SATURDAY));
        assertTrue(c.appliesOn(SUNDAY));
        assertFalse(c.appliesOn(MONDAY));
    }

    @Test
    void respetaElRangoDeFechasIncluyendoLosExtremos() {
        var c = weekend(SATURDAY, SUNDAY);

        assertTrue(c.appliesOn(SATURDAY));
        assertTrue(c.appliesOn(SUNDAY));
        assertFalse(c.appliesOn(SATURDAY.plusWeeks(1)));
        assertFalse(c.appliesOn(SATURDAY.minusWeeks(1)));
    }

    @Test
    void solapaSoloDentroDeLaFranja() {
        var c = weekend(null, null);

        assertTrue(c.overlaps(SATURDAY, LocalTime.of(13, 0), LocalTime.of(14, 0)));
        assertTrue(c.overlaps(SATURDAY, LocalTime.of(15, 0), LocalTime.of(16, 0)));
        assertFalse(c.overlaps(SATURDAY, LocalTime.of(12, 0), LocalTime.of(13, 30)), "termina justo al empezar el cierre");
        assertFalse(c.overlaps(SATURDAY, LocalTime.of(15, 30), LocalTime.of(17, 0)), "empieza justo al terminar");
        assertFalse(c.overlaps(MONDAY, LocalTime.of(13, 0), LocalTime.of(14, 0)), "lunes no se aplica");
    }

    @Test
    void validaLosDatos() {
        assertThrows(IllegalArgumentException.class, () -> new RecurringClosure(null, 1L, Set.of(),
                LocalTime.of(13, 0), LocalTime.of(14, 0), null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new RecurringClosure(null, 1L, Set.of(DayOfWeek.MONDAY),
                LocalTime.of(14, 0), LocalTime.of(14, 0), null, null, null));
        assertThrows(IllegalArgumentException.class, () -> weekend(SUNDAY, SATURDAY));
    }

    @Test
    void terminaCuandoPasaLaFechaLimite() {
        assertTrue(weekend(null, SATURDAY).endedBefore(SUNDAY));
        assertFalse(weekend(null, SATURDAY).endedBefore(SATURDAY));
        assertFalse(weekend(null, null).endedBefore(MONDAY));
    }
}
