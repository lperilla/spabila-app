package com.spabila.application.notification;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.model.BookingDetail;
import com.spabila.domain.notification.service.NotificationFactory;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.util.HashMap;
import java.util.Objects;
import java.util.List;
import java.util.Map;

/**
 * Avisa al dueño de las reservas. Un aviso por operación, aunque afecte a varias reservas (una serie). Sus
 * preferencias deciden si se envía: por defecto no se avisa de lo que hace él mismo, solo de lo que hace otra persona.
 * Se llama dentro de la unidad de trabajo de la operación, para que el aviso y la operación se guarden juntos.
 */
public class BookingNotifier {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final NotificationGate gate;
    private final NotificationFactory factory;

    public BookingNotifier(UserPort users, SpacePort spaces, LocationPort locations,
                           NotificationGate gate, NotificationFactory factory) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.gate = gate;
        this.factory = factory;
    }

    public void created(User owner, List<Booking> created) {
        gate.enqueue(owner, true, factory.bookingsCreated(owner, details(created)));
    }

    /** @param actor quien hizo el cambio (si no es el dueño, el aviso lo dice) */
    public void changed(List<Booking> changed, User actor) {
        User owner = owner(changed);
        gate.enqueue(owner, isOwner(owner, actor), factory.bookingsChanged(owner, details(changed), actor));
    }

    public void cancelled(List<Booking> cancelled, User actor) {
        User owner = owner(cancelled);
        gate.enqueue(owner, isOwner(owner, actor), factory.bookingsCancelled(owner, details(cancelled), actor));
    }

    private static boolean isOwner(User owner, User actor) {
        return actor != null && Objects.equals(owner.id(), actor.id());
    }

    private User owner(List<Booking> bookings) {
        long userId = bookings.get(0).userId();
        return users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
    }

    private List<BookingDetail> details(List<Booking> bookings) {
        Map<Long, Space> roomCache = new HashMap<>();
        Map<Long, Location> placeCache = new HashMap<>();
        return bookings.stream().map(b -> {
            Space space = roomCache.computeIfAbsent(b.spaceId(), id -> spaces.findById(id)
                    .orElseThrow(() -> new NotFoundException("Space", id)));
            Location location = placeCache.computeIfAbsent(space.locationId(), id -> locations.findById(id)
                    .orElseThrow(() -> new NotFoundException("Location", id)));
            return new BookingDetail(b, space, location);
        }).toList();
    }
}
