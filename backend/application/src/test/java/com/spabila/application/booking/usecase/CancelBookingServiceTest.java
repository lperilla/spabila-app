package com.spabila.application.booking.usecase;

import static com.spabila.application.notification.NotificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.spabila.domain.booking.command.CancelBookingCommand;
import com.spabila.domain.booking.command.FinishBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Cancelar y finalizar antes: los dos avisan al dueño con la invitación que corresponde. */
class CancelBookingServiceTest {

    private static final Instant NOW = Instant.parse("2030-01-01T10:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final CancelBookingService cancel = new CancelBookingService(users, bookings, CLOCK, directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, CLOCK));
    private final FinishBookingService finish = new FinishBookingService(users, bookings, CLOCK, directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, CLOCK));

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "o@b.es", "Otro", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(1L)).thenReturn(Optional.of(new User(1L, "ad@b.es", "Admin", Role.ADMIN, UserStatus.ACTIVE)));
        when(spaces.findById(3L)).thenReturn(Optional.of(new Space(3L, 1L, "Sala", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(new Location(1L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true)));
        when(bookings.update(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private void givenBooking(Instant start, Instant end) {
        when(bookings.findById(5L)).thenReturn(Optional.of(
                new Booking(5L, 7, 3, new TimeInterval(start, end), BookingStatus.CONFIRMED, "Ensayo")));
    }

    @Test
    void cancellingSendsACancelInviteToTheOwner() {
        givenBooking(Instant.parse("2030-01-02T10:00:00Z"), Instant.parse("2030-01-02T11:00:00Z"));

        cancel.execute(new CancelBookingCommand(7, 5));

        var sent = enqueued(notifications);
        assertEquals(1, sent.size());
        assertEquals(NotificationType.BOOKING_CANCELLED, sent.get(0).type());
        assertEquals("a@b.es", sent.get(0).recipientEmail());
        assertEquals(CalendarInvite.Method.CANCEL, sent.get(0).invite().method());
        assertEquals("booking-5@spabila", sent.get(0).invite().events().get(0).uid());
        assertNull(sent.get(0).data().get("actorName"));
    }

    @Test
    void whenAnAdminCancelsTheOwnerIsToldAndGetsTheNotice() {
        givenBooking(Instant.parse("2030-01-02T10:00:00Z"), Instant.parse("2030-01-02T11:00:00Z"));

        cancel.execute(new CancelBookingCommand(1, 5));

        var notice = enqueued(notifications).get(0);
        assertEquals("a@b.es", notice.recipientEmail(), "el aviso es del dueño, no del administrador");
        assertEquals("Admin", notice.data().get("actorName"));
    }

    @Test
    void aStrangerCannotCancelAndNothingIsSent() {
        givenBooking(Instant.parse("2030-01-02T10:00:00Z"), Instant.parse("2030-01-02T11:00:00Z"));

        assertThrows(RuleViolationException.class, () -> cancel.execute(new CancelBookingCommand(8, 5)));

        verifyNoInteractions(notifications);
        verify(bookings, never()).update(any());
    }

    @Test
    void finishingEarlySendsAnUpdatedInvite() {
        givenBooking(Instant.parse("2030-01-01T10:00:00Z"), Instant.parse("2030-01-01T12:00:00Z"));

        finish.execute(new FinishBookingCommand(7, 5));

        var notice = enqueued(notifications).get(0);
        assertEquals(NotificationType.BOOKING_UPDATED, notice.type());
        assertEquals(CalendarInvite.Method.REQUEST, notice.invite().method());
        assertEquals(NOW, notice.invite().events().get(0).end());
    }
}
