package com.spabila.domain.booking.model;

import java.util.Set;

/**
 * Qué hacer si alguna fecha de una serie no se puede reservar. {@code FAIL} (por defecto): no se guarda nada.
 * {@code SKIP_CONFLICTS}: se omiten solo las fechas con un conflicto puntual (sala ocupada o cierre) y se guarda el resto.
 */
public enum ConflictPolicy {
    FAIL,
    SKIP_CONFLICTS;

    private static final Set<String> SKIPPABLE = Set.of("SLOT_UNAVAILABLE", "LOCATION_CLOSED");

    /** Solo los conflictos puntuales se pueden omitir; los errores que afectan a todas las fechas siguen bloqueando. */
    public static boolean isSkippable(String code) {
        return SKIPPABLE.contains(code);
    }

    public static ConflictPolicy orDefault(ConflictPolicy policy) {
        return policy == null ? FAIL : policy;
    }
}
