package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.CancelBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class CancelBookingSeriesServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final CancelBookingSeriesService service = new CancelBookingSeriesService(users, bookings,
            Clock.fixed(NOW, ZoneOffset.UTC), directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));

    private static Booking occurrence(long id, String start, String seriesId) {
        Instant s = Instant.parse(start);
        return new Booking(id, 7, 1, new TimeInterval(s, s.plusSeconds(3600)), BookingStatus.CONFIRMED, null, seriesId);
    }

    private final Booking first = occurrence(1, "2027-01-11T11:00:00Z", "s1");
    private final Booking second = occurrence(2, "2027-01-18T11:00:00Z", "s1");
    private final Booking third = occurrence(3, "2027-01-25T11:00:00Z", "s1");

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "o@b.es", "Otro", Role.USER, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(
                new Location(1L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true)));
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(first, second, third));
        when(bookings.updateAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void cancelsThisAndFollowingOccurrencesOnly() {
        when(bookings.findById(2L)).thenReturn(Optional.of(second));

        List<Booking> result = service.execute(new CancelBookingSeriesCommand(7, 2));

        assertEquals(List.of(2L, 3L), result.stream().map(Booking::id).toList());
        assertTrue(result.stream().allMatch(b -> b.status() == BookingStatus.CANCELLED));
    }

    @Test
    void rejectsABookingThatIsNotPartOfASeries() {
        when(bookings.findById(5L)).thenReturn(Optional.of(
                new Booking(5L, 7, 1, first.interval(), BookingStatus.CONFIRMED, null)));

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(new CancelBookingSeriesCommand(7, 5)));

        assertEquals("NOT_RECURRING", ex.code());
    }

    @Test
    void rejectsSomeoneElsesSeries() {
        when(bookings.findById(1L)).thenReturn(Optional.of(first));

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(new CancelBookingSeriesCommand(8, 1)));

        assertEquals("NOT_OWNER", ex.code());
        verify(bookings, never()).updateAll(anyList());
    }

    @Test
    void doesNotCancelWhenTheSelectedOccurrenceAlreadyStarted() {
        var started = occurrence(9, "2027-01-10T09:30:00Z", "s1");
        when(bookings.findById(9L)).thenReturn(Optional.of(started));
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(started, first));

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(new CancelBookingSeriesCommand(7, 9)));

        assertEquals("ALREADY_STARTED", ex.code());
        verify(bookings, never()).updateAll(anyList());
    }

    @Test
    void cancellingThisAndTheFollowingSendsOneNoticeWithOneCancelEach() {
        when(bookings.findById(2L)).thenReturn(Optional.of(second));

        service.execute(new CancelBookingSeriesCommand(7, 2));

        var sent = enqueued(notifications);
        assertEquals(1, sent.size(), "un solo correo aunque se cancelen varias");
        assertEquals(NotificationType.BOOKING_CANCELLED, sent.get(0).type());
        assertEquals(CalendarInvite.Method.CANCEL, sent.get(0).invite().method());
        assertEquals(List.of("booking-2@spabila", "booking-3@spabila"),
                sent.get(0).invite().events().stream().map(e -> e.uid()).toList());
    }

    @Test
    void aRejectedCancellationSendsNothing() {
        when(bookings.findById(1L)).thenReturn(Optional.of(first));
        assertThrows(RuleViolationException.class, () -> service.execute(new CancelBookingSeriesCommand(8, 1)));
        verifyNoInteractions(notifications);
    }
}
