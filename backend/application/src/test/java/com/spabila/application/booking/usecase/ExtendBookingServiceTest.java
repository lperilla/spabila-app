package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.ExtendBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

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

import java.time.*;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExtendBookingServiceTest {

    private final Instant now = Instant.parse("2030-01-01T10:30:00Z"); // 11:30 en Madrid
    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final ExtendBookingService service = new ExtendBookingService(users, spaces, schedules, bookings,
            Clock.fixed(now, ZoneOffset.UTC), directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, Clock.fixed(now, ZoneOffset.UTC)));

    @BeforeEach
    void setUp() {
        when(users.findById(10L)).thenReturn(Optional.of(new User(10L, "a@a.es", "A", Role.USER, UserStatus.ACTIVE)));
        when(locations.findById(1L)).thenReturn(Optional.of(
                new Location(1L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true)));
        when(spaces.findById(3L)).thenReturn(Optional.of(new Space(3L, 1L, "Sala", null, 10, true, 15)));
        var slots = Arrays.stream(DayOfWeek.values())
                .map(d -> new OpeningSlot(d, LocalTime.of(8, 0), LocalTime.of(22, 0))).toList();
        when(schedules.load(1L)).thenReturn(new LocationSchedule(ZoneId.of("Europe/Madrid"), slots, List.of()));
        when(bookings.update(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bookings.findById(1L)).thenReturn(Optional.of(new Booking(1L, 10L, 3L,
                new TimeInterval(Instant.parse("2030-01-01T10:00:00Z"), Instant.parse("2030-01-01T11:00:00Z")),
                BookingStatus.CONFIRMED, null)));
    }

    @Test
    void extendsInProgressBooking() {
        var result = service.execute(new ExtendBookingCommand(10L, 1L, Instant.parse("2030-01-01T12:00:00Z")));
        assertEquals(Instant.parse("2030-01-01T12:00:00Z"), result.interval().end());
    }

    @Test
    void rejectsExtensionBeyondClosingTime() {
        // 22:00 Madrid = 21:00Z; 21:15Z queda fuera de horario
        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new ExtendBookingCommand(10L, 1L, Instant.parse("2030-01-01T21:15:00Z"))));
        assertEquals(LocationSchedule.OUTSIDE_HOURS, ex.code());
        verify(bookings, never()).update(any());
    }

    @Test
    void strangerCannotExtend() {
        when(users.findById(11L)).thenReturn(Optional.of(new User(11L, "b@a.es", "B", Role.USER, UserStatus.ACTIVE)));
        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new ExtendBookingCommand(11L, 1L, Instant.parse("2030-01-01T12:00:00Z"))));
        assertEquals("NOT_OWNER", ex.code());
    }

    @Test
    void extendingSendsAnUpdatedInvite() {
        service.execute(new ExtendBookingCommand(10L, 1L, Instant.parse("2030-01-01T12:00:00Z")));

        var notice = enqueued(notifications).get(0);
        assertEquals(NotificationType.BOOKING_UPDATED, notice.type());
        assertEquals("a@a.es", notice.recipientEmail());
        assertEquals(CalendarInvite.Method.REQUEST, notice.invite().method());
    }

    @Test
    void aRejectedExtensionSendsNothing() {
        assertThrows(RuleViolationException.class,
                () -> service.execute(new ExtendBookingCommand(10L, 1L, Instant.parse("2030-01-01T21:15:00Z"))));
        verifyNoInteractions(notifications);
    }
}
