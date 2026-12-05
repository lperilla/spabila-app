package com.spabila.domain.shared.error;

import java.util.List;

/** El cambio pedido dejaría inválidas reservas futuras: se rechaza y se informa de cuáles son. */
public class AffectsBookingsException extends DomainException {

    private final List<Long> bookingIds;

    public AffectsBookingsException(List<Long> bookingIds) {
        super("AFFECTS_BOOKINGS",
                "El cambio afecta a " + bookingIds.size() + " reserva(s) futura(s). Resuélvelas antes de continuar.");
        this.bookingIds = List.copyOf(bookingIds);
    }

    /** @throws AffectsBookingsException si la lista no está vacía */
    public static void requireNone(List<Long> affectedBookingIds) {
        if (!affectedBookingIds.isEmpty()) {
            throw new AffectsBookingsException(affectedBookingIds);
        }
    }

    public List<Long> bookingIds() {
        return bookingIds;
    }
}
