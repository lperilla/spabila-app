package com.spabila.domain.booking.model;

/** Qué pasaría con una fecha de la serie al aplicar un cambio. */
public enum PreviewState {
    /** La reserva existe y se mantiene (con los cambios pedidos). */
    KEEP,
    /** Se crearía una reserva nueva. */
    CREATE,
    /** La reserva existente se cancelaría (su día ya no está en el patrón). */
    CANCEL,
    /** La fecha no es posible; {@code code} dice por qué. */
    CONFLICT
}
