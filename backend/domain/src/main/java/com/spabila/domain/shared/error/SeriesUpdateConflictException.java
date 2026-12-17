package com.spabila.domain.shared.error;

import java.time.Instant;
import java.util.List;

/** Alguna ocurrencia afectada por la modificación de una serie no es válida: no se guarda ninguna. */
public class SeriesUpdateConflictException extends DomainException {

    /** Una ocurrencia que no puede quedar como se pide, con el código de la regla incumplida. */
    public record Conflict(long bookingId, Instant start, String code) {
    }

    private final List<Conflict> conflicts;

    public SeriesUpdateConflictException(List<Conflict> conflicts) {
        super("SERIES_UPDATE_CONFLICT",
                "El cambio no es posible en " + conflicts.size() + " reserva(s) de la serie. No se ha modificado ninguna.");
        this.conflicts = List.copyOf(conflicts);
    }

    public List<Conflict> conflicts() {
        return conflicts;
    }
}
