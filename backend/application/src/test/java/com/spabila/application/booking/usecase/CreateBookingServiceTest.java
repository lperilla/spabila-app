package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

import com.spabila.domain.booking.command.CreateBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreateBookingServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    // Domingo 2027-01-10 a las 10:00 UTC. Las reservas de prueba son el lunes 11 (11:00 UTC = 12:00 Madrid).
    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private static final Instant START = Instant.parse("2027-01-11T11:00:00Z");
    private static final Instant END = Instant.parse("2027-01-11T12:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final BookingPort bookings = mock(BookingPort.class);

    private final NotificationPort notifications = mock(NotificationPort.class);
    private final CreateBookingService service = new CreateBookingService(
            users, spaces, locations, schedules, bookings, new BookingPolicy(), Clock.fixed(NOW, ZoneOffset.UTC),
            directUnitOfWork(), bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(
                new Location(1L, "Centro", null, null, MADRID, true)));
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID,
                List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0))), List.of()));
        when(bookings.createIfAvailable(any())).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            return new Booking(100L, b.userId(), b.spaceId(), b.interval(), b.status(), b.reason());
        });
    }

    private CreateBookingCommand command(long userId, long spaceId, Instant start, Instant end) {
        return new CreateBookingCommand(userId, spaceId, start, end, "Reunión");
    }

    @Test
    void createsConfirmedBookingWhenValid() {
        var result = service.execute(command(7, 1, START, END));

        assertEquals(100L, result.id());
        assertEquals(BookingStatus.CONFIRMED, result.status());
        verify(bookings).createIfAvailable(any());
    }

    @Test
    void failsWhenSpaceDoesNotExist() {
        assertThrows(NotFoundException.class, () -> service.execute(command(7, 99, START, END)));
        verify(bookings, never()).createIfAvailable(any());
    }

    @Test
    void rejectsUserThatIsNotActive() {
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "p@b.es", "Pep", Role.USER, UserStatus.PENDING)));
        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(8, 1, START, END)));
        assertEquals("USER_NOT_ACTIVE", ex.code());
        verify(bookings, never()).createIfAvailable(any());
    }

    @Test
    void rejectsInactiveLocation() {
        when(locations.findById(1L)).thenReturn(Optional.of(
                new Location(1L, "Centro", null, null, MADRID, false)));
        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(7, 1, START, END)));
        assertEquals("LOCATION_INACTIVE", ex.code());
    }

    @Test
    void rejectsBookingInThePast() {
        assertThrows(RuleViolationException.class, () -> service.execute(command(7, 1,
                Instant.parse("2027-01-10T09:00:00Z"), Instant.parse("2027-01-10T10:00:00Z"))));
        verify(bookings, never()).createIfAvailable(any());
    }

    @Test
    void rejectsBookingOutsideOpeningHours() {
        // Lunes 20:00-21:00 UTC = 21:00-22:00 Madrid, cerrado desde las 20:00
        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(7, 1,
                Instant.parse("2027-01-11T20:00:00Z"), Instant.parse("2027-01-11T21:00:00Z"))));
        assertEquals(LocationSchedule.OUTSIDE_HOURS, ex.code());
        verify(bookings, never()).createIfAvailable(any());
    }

    @Test
    void sendsOneNoticeWithARequestInviteToTheOwner() {
        service.execute(command(7, 1, START, END));

        var sent = enqueued(notifications);
        assertEquals(1, sent.size());
        var notice = sent.get(0);
        assertEquals(NotificationType.BOOKING_CREATED, notice.type());
        assertEquals("a@b.es", notice.recipientEmail());
        assertEquals(CalendarInvite.Method.REQUEST, notice.invite().method());
        assertEquals("booking-100@spabila", notice.invite().events().get(0).uid());
        assertEquals("Sala · Centro", notice.invite().events().get(0).summary());
    }

    @Test
    void sendsNothingWhenTheBookingIsNotCreated() {
        assertThrows(NotFoundException.class, () -> service.execute(command(7, 99, START, END)));
        doThrow(new RuleViolationException("SLOT_UNAVAILABLE", "ocupado")).when(bookings).createIfAvailable(any());
        assertThrows(RuleViolationException.class, () -> service.execute(command(7, 1, START, END)));

        verifyNoInteractions(notifications);
    }
}
