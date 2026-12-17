package com.spabila.domain.booking.model;

/** Qué reservas de una serie alcanza una modificación. Siempre explícito: no hay valor por omisión. */
public enum EditScope {
    /** Solo la ocurrencia seleccionada. */
    THIS_OCCURRENCE,
    /** La seleccionada y las posteriores de su serie; las anteriores no se tocan. */
    THIS_AND_FOLLOWING,
    /** Todas las ocurrencias de la serie que aún no han empezado, también las anteriores a la seleccionada. */
    ENTIRE_SERIES
}
