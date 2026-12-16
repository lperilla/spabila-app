package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.UpdateBookingSeriesStyleCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.spabila.application.notification.NotificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class UpdateBookingSeriesStyleServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final UpdateBookingSeriesStyleService service = new UpdateBookingSeriesStyleService(users, bookings,
            Clock.fixed(NOW, ZoneOffset.UTC), directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));

    private static Booking occurrence(long id, String start) {
        Instant s = Instant.parse(start);
        return new Booking(id, 7, 1, new TimeInterval(s, s.plusSeconds(3600)), BookingStatus.CONFIRMED, "Antiguo", "s1");
    }

    private final Booking first = occurrence(1, "2027-01-11T11:00:00Z");
    private final Booking second = occurrence(2, "2027-01-18T11:00:00Z");
    private final Booking third = occurrence(3, "2027-01-25T11:00:00Z");

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "o@b.es", "Otro", Role.USER, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(
                new Location(1L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true)));
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(first, second, third));
        when(bookings.updateAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(bookings.findById(1L)).thenReturn(Optional.of(first));
    }

    @Test
    void restylesOnlyTheFollowingOccurrencesAndKeepsTimeAndRoom() {
        var result = service.execute(new UpdateBookingSeriesStyleCommand(7, 1, "Yoga", "teal", "🧘"));

        assertEquals(List.of(2L, 3L), result.stream().map(Booking::id).toList());
        assertTrue(result.stream().allMatch(b -> "Yoga".equals(b.reason()) && "teal".equals(b.color())
                && "🧘".equals(b.emoji()) && "s1".equals(b.seriesId())));
        assertEquals(second.interval(), result.get(0).interval());
        assertEquals(second.spaceId(), result.get(0).spaceId());
    }

    @Test
    void nullValuesRemoveTheStyle() {
        var result = service.execute(new UpdateBookingSeriesStyleCommand(7, 1, null, null, null));

        assertTrue(result.stream().allMatch(b -> b.reason() == null && b.color() == null && b.emoji() == null));
    }

    @Test
    void skipsFollowingOccurrencesThatAlreadyStarted() {
        var past = occurrence(4, "2027-01-10T09:30:00Z");
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(past, first, second));
        when(bookings.findById(4L)).thenReturn(Optional.of(past));

        var result = service.execute(new UpdateBookingSeriesStyleCommand(7, 4, "X", null, null));

        assertEquals(List.of(1L, 2L), result.stream().map(Booking::id).toList());
    }

    @Test
    void doesNothingWhenThereAreNoFollowingOccurrences() {
        when(bookings.findById(3L)).thenReturn(Optional.of(third));

        var result = service.execute(new UpdateBookingSeriesStyleCommand(7, 3, "X", null, null));

        assertTrue(result.isEmpty());
        verify(bookings, never()).updateAll(anyList());
        verifyNoInteractions(notifications);
    }

    @Test
    void rejectsABookingThatIsNotPartOfASeries() {
        when(bookings.findById(5L)).thenReturn(Optional.of(
                new Booking(5L, 7, 1, first.interval(), BookingStatus.CONFIRMED, null)));

        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new UpdateBookingSeriesStyleCommand(7, 5, "X", null, null)));

        assertEquals("NOT_RECURRING", ex.code());
    }

    @Test
    void rejectsSomeoneElsesSeries() {
        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new UpdateBookingSeriesStyleCommand(8, 1, "X", null, null)));

        assertEquals("NOT_OWNER", ex.code());
        verify(bookings, never()).updateAll(anyList());
    }

    @Test
    void rejectsAnInvalidColor() {
        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new UpdateBookingSeriesStyleCommand(7, 1, "X", "#ff0000", null)));

        assertEquals("INVALID_COLOR", ex.code());
        verify(bookings, never()).updateAll(anyList());
    }

    @Test
    void anAdministratorChangingSomeoneElsesSeriesSendsOneNoticeToTheOwner() {
        when(users.findById(9L)).thenReturn(Optional.of(new User(9L, "g@b.es", "Gestor", Role.ADMIN, UserStatus.ACTIVE)));

        service.execute(new UpdateBookingSeriesStyleCommand(9, 1, "Yoga", "teal", null));

        var sent = enqueued(notifications);
        assertEquals(1, sent.size(), "un solo correo aunque cambien varias");
        assertEquals(NotificationType.BOOKING_UPDATED, sent.get(0).type());
    }
}
