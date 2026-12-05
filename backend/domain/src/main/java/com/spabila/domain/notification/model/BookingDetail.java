package com.spabila.domain.notification.model;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.space.model.Space;

/** Una reserva con su sala y su lugar, que es lo que necesita un aviso para describirla. */
public record BookingDetail(Booking booking, Space space, Location location) {
}
