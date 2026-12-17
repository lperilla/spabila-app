package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

import com.spabila.domain.booking.command.UpdateBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.LocationPort;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UpdateBookingServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    // Lunes 11 de enero de 2027: 12:00-13:00 Madrid (la reserva existente) y 15:00-16:00 Madrid (el destino).
    private static final Instant START = Instant.parse("2027-01-11T11:00:00Z");
    private static final Instant END = Instant.parse("2027-01-11T12:00:00Z");
    private static final Instant NEW_START = Instant.parse("2027-01-11T14:00:00Z");
    private static final Instant NEW_END = Instant.parse("2027-01-11T15:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final BookingPort bookings = mock(BookingPort.class);

    private final NotificationPort notifications = mock(NotificationPort.class);
    private final UpdateBookingService service = new UpdateBookingService(
            users, spaces, locations, schedules, bookings, new BookingPolicy(), Clock.fixed(NOW, ZoneOffset.UTC),
            directUnitOfWork(), bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "o@b.es", "Otro", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(1L)).thenReturn(Optional.of(new User(1L, "ad@b.es", "Admin", Role.ADMIN, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 30)));
        when(spaces.findById(2L)).thenReturn(Optional.of(new Space(2L, 1L, "Sala 2", null, 10, true, 30)));
        when(locations.findById(1L)).thenReturn(Optional.of(new Location(1L, "Centro", null, null, MADRID, true)));
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID,
                List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0))), List.of()));
        when(bookings.findById(5L)).thenReturn(Optional.of(
                new Booking(5L, 7, 1, new TimeInterval(START, END), BookingStatus.CONFIRMED, "Antes", "serie")));
        when(bookings.update(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private UpdateBookingCommand command(long actor, long spaceId, Instant start, Instant end) {
        return new UpdateBookingCommand(actor, 5, spaceId, start, end, "Después");
    }

    @Test
    void movesTheBookingToAnotherRoomAndTime() {
        var result = service.execute(command(7, 2, NEW_START, NEW_END));

        assertEquals(5L, result.id());
        assertEquals(2L, result.spaceId());
        assertEquals(NEW_START, result.interval().start());
        assertEquals("Después", result.reason());
        assertEquals("serie", result.seriesId());
        verify(bookings).update(any());
    }

    @Test
    void aBookingMadeOnTheOldQuarterHourGridCanChangeItsReasonButNotMoveOffTheGrid() {
        var start = Instant.parse("2027-01-11T11:15:00Z");
        var end = Instant.parse("2027-01-11T11:45:00Z");
        when(bookings.findById(9L)).thenReturn(Optional.of(
                new Booking(9L, 7, 1, new TimeInterval(start, end), BookingStatus.CONFIRMED, "Antes")));

        var result = service.execute(new UpdateBookingCommand(7, 9, 1, start, end, "Otro motivo"));
        assertEquals("Otro motivo", result.reason());

        var moved = assertThrows(RuleViolationException.class, () -> service.execute(
                new UpdateBookingCommand(7, 9, 1, start.plusSeconds(600), end.plusSeconds(600), "Otro motivo")));
        assertEquals("NOT_ALIGNED", moved.code());
    }

    @Test
    void adminCanMoveSomeoneElsesBooking() {
        assertDoesNotThrow(() -> service.execute(command(1, 1, NEW_START, NEW_END)));
    }

    @Test
    void strangerCannotMoveIt() {
        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(8, 1, NEW_START, NEW_END)));
        assertEquals("NOT_OWNER", ex.code());
        verify(bookings, never()).update(any());
    }

    @Test
    void rejectsMovingToThePastOrOutsideOpeningHours() {
        var past = assertThrows(RuleViolationException.class, () -> service.execute(command(7, 1,
                Instant.parse("2027-01-10T08:00:00Z"), Instant.parse("2027-01-10T09:00:00Z"))));
        assertEquals("START_IN_PAST", past.code());

        // 20:00-21:00 UTC = 21:00-22:00 Madrid, cerrado.
        var closed = assertThrows(RuleViolationException.class, () -> service.execute(command(7, 1,
                Instant.parse("2027-01-11T20:00:00Z"), Instant.parse("2027-01-11T21:00:00Z"))));
        assertEquals(LocationSchedule.OUTSIDE_HOURS, closed.code());
        verify(bookings, never()).update(any());
    }

    @Test
    void rejectsMovingABookingThatAlreadyStarted() {
        when(bookings.findById(6L)).thenReturn(Optional.of(new Booking(6L, 7, 1,
                new TimeInterval(Instant.parse("2027-01-10T09:30:00Z"), Instant.parse("2027-01-10T11:00:00Z")),
                BookingStatus.CONFIRMED, null)));

        var ex = assertThrows(RuleViolationException.class, () ->
                service.execute(new UpdateBookingCommand(7, 6, 1, NEW_START, NEW_END, null)));

        assertEquals("ALREADY_STARTED", ex.code());
    }

    @Test
    void propagatesTheOverlapReportedByTheStorage() {
        when(bookings.update(any())).thenThrow(
                new RuleViolationException("SLOT_UNAVAILABLE", "El espacio ya está reservado en ese horario"));

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(7, 2, NEW_START, NEW_END)));

        assertEquals("SLOT_UNAVAILABLE", ex.code());
    }

    @Test
    void theOwnerGetsAnUpdatedInviteWithTheSameUid() {
        service.execute(command(7, 2, NEW_START, NEW_END));

        var notice = enqueued(notifications).get(0);
        assertEquals(NotificationType.BOOKING_UPDATED, notice.type());
        assertEquals("a@b.es", notice.recipientEmail());
        assertEquals(CalendarInvite.Method.REQUEST, notice.invite().method());
        assertEquals("booking-5@spabila", notice.invite().events().get(0).uid());
        assertEquals("Sala 2 · Centro", notice.invite().events().get(0).summary());
        assertNull(notice.data().get("actorName"));
    }

    @Test
    void whenAnAdminMovesItTheOwnerIsToldWho() {
        service.execute(command(1, 1, NEW_START, NEW_END));

        var notice = enqueued(notifications).get(0);
        assertEquals("a@b.es", notice.recipientEmail());
        assertEquals("Admin", notice.data().get("actorName"));
    }

    @Test
    void aRejectedChangeSendsNothing() {
        assertThrows(RuleViolationException.class, () -> service.execute(command(8, 1, NEW_START, NEW_END)));
        verifyNoInteractions(notifications);
    }
}
