package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.util.List;

/**
 * Paleta cerrada de colores que una reserva puede llevar. Se guarda el identificador, nunca un valor CSS libre, de
 * modo que ningún dato de la base puede inyectar estilos y cada color tiene su contraste revisado en la interfaz.
 * Si cambia la lista, cambiarla también en {@code domain/booking/bookingColor.ts} del frontend.
 */
public final class BookingColor {

    public static final List<String> PALETTE = List.of(
            "rose", "orange", "amber", "lime", "emerald", "teal", "sky", "indigo", "violet", "slate");

    private BookingColor() {
    }

    /** Devuelve el color tal cual si es de la paleta, {@code null} si no hay (vacío o nulo) y falla si no es válido. */
    public static String normalize(String color) {
        if (color == null || color.isBlank()) {
            return null;
        }
        if (!PALETTE.contains(color)) {
            throw new RuleViolationException("INVALID_COLOR", "El color de la reserva no es válido");
        }
        return color;
    }
}
