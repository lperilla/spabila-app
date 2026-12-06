package com.spabila.domain.notification.service;

import com.spabila.domain.notification.model.BookingDetail;
import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Construye los avisos a partir de los hechos del dominio. No envía ni guarda nada. */
public class NotificationFactory {

    /** Origen de la versión de los eventos: los segundos desde aquí crecen siempre, sin guardar un contador. */
    private static final Instant SEQUENCE_ORIGIN = Instant.parse("2026-01-01T00:00:00Z");

    private final Clock clock;

    public NotificationFactory(Clock clock) {
        this.clock = clock;
    }

    public Notification accountRequested(User user) {
        return to(NotificationType.ACCOUNT_REQUESTED, user, Map.of());
    }

    public Notification adminNewRequest(User admin, User requester) {
        return to(NotificationType.ADMIN_NEW_REQUEST, admin,
                Map.of("requesterName", String.valueOf(requester.fullName()), "requesterEmail", requester.email()));
    }

    /** @return el aviso del nuevo estado de la cuenta, o null si ese cambio no se avisa */
    public Notification accountStatusChanged(User user, UserStatus previous) {
        NotificationType type = switch (user.status()) {
            case ACTIVE -> previous == UserStatus.BLOCKED
                    ? NotificationType.ACCOUNT_REACTIVATED : NotificationType.ACCOUNT_APPROVED;
            case REJECTED -> NotificationType.ACCOUNT_REJECTED;
            case BLOCKED -> NotificationType.ACCOUNT_BLOCKED;
            case PENDING -> null;
        };
        return type == null ? null : to(type, user, Map.of());
    }

    public Notification passwordChanged(User user) {
        return to(NotificationType.PASSWORD_CHANGED, user, Map.of());
    }

    /** Aviso de que un administrador fijó una contraseña temporal. Nunca lleva la contraseña. */
    public Notification passwordResetByAdmin(User user) {
        return to(NotificationType.PASSWORD_RESET_BY_ADMIN, user, Map.of());
    }

    public Notification accountDeleted(User user) {
        return to(NotificationType.ACCOUNT_DELETED, user, Map.of());
    }

    public Notification profileUpdated(User user) {
        return to(NotificationType.PROFILE_UPDATED, user, Map.of());
    }

    /**
     * Aviso de reservas creadas (una o una serie), con su invitación.
     */
    public Notification bookingsCreated(User owner, List<BookingDetail> details) {
        NotificationType type = details.size() > 1 ? NotificationType.BOOKING_SERIES_CREATED
                : NotificationType.BOOKING_CREATED;
        return withInvite(type, owner, details, CalendarInvite.Method.REQUEST, null);
    }

    /** Reserva modificada, ampliada o acortada: el evento del calendario se actualiza. */
    public Notification bookingsChanged(User owner, List<BookingDetail> details, User actor) {
        return withInvite(NotificationType.BOOKING_UPDATED, owner, details, CalendarInvite.Method.REQUEST, actor);
    }

    /** Una o varias reservas canceladas: un solo aviso con una cancelación por reserva. */
    public Notification bookingsCancelled(User owner, List<BookingDetail> details, User actor) {
        return withInvite(NotificationType.BOOKING_CANCELLED, owner, details, CalendarInvite.Method.CANCEL, actor);
    }

    private Notification withInvite(NotificationType type, User owner, List<BookingDetail> details,
                                    CalendarInvite.Method method, User actor) {
        if (details.isEmpty()) {
            throw new IllegalArgumentException("Faltan las reservas del aviso");
        }
        int sequence = sequence();
        List<CalendarEvent> events = details.stream().map(d -> event(d, sequence, method)).toList();
        Map<String, String> data = new LinkedHashMap<>();
        data.put("timezone", details.get(0).location().timezone().getId());
        data.put("count", String.valueOf(details.size()));
        // Solo se menciona a quien actuó si no es el propio dueño (p. ej. un administrador).
        if (actor != null && actor.id() != null && !actor.id().equals(owner.id())) {
            data.put("actorName", String.valueOf(actor.fullName()));
        }
        return new Notification(type, owner.email(), owner.fullName(), data,
                new CalendarInvite(method, events));
    }

    private CalendarEvent event(BookingDetail d, int sequence, CalendarInvite.Method method) {
        var booking = d.booking();
        String place = d.location().name();
        String location = d.space().name() + ", " + place
                + (d.location().address() == null ? "" : " (" + d.location().address() + ")");
        String description = method == CalendarInvite.Method.CANCEL || booking.reason() == null
                ? "" : booking.reason();
        return new CalendarEvent("booking-" + booking.id() + "@spabila", sequence,
                booking.interval().start(), booking.interval().end(),
                d.space().name() + " · " + place, location, description);
    }

    private int sequence() {
        return (int) (clock.instant().getEpochSecond() - SEQUENCE_ORIGIN.getEpochSecond());
    }

    private Notification to(NotificationType type, User user, Map<String, String> data) {
        return new Notification(type, user.email(), user.fullName(), data, null);
    }
}
