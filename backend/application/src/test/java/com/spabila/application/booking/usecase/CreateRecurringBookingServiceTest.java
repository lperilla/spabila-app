package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.model.RecurrencePattern;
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
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreateRecurringBookingServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    // Lunes 11 de enero de 2027, 12:00-13:00 en Madrid.
    private static final Instant START = Instant.parse("2027-01-11T11:00:00Z");
    private static final Instant END = Instant.parse("2027-01-11T12:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final BookingPort bookings = mock(BookingPort.class);

    private final NotificationPort notifications = mock(NotificationPort.class);
    private final CreateRecurringBookingService service = new CreateRecurringBookingService(
            users, spaces, locations, schedules, bookings, new BookingPolicy(), Clock.fixed(NOW, ZoneOffset.UTC),
            directUnitOfWork(), bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(new Location(1L, "Centro", null, null, MADRID, true)));
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID,
                List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0))), List.of()));
        when(bookings.findConfirmedBySpaceBetween(anyLong(), any(), any())).thenReturn(List.of());
        when(bookings.createAllIfAvailable(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    private CreateRecurringBookingCommand command(int occurrences) {
        return new CreateRecurringBookingCommand(7, 1, START, END, "Catequesis", occurrences);
    }

    @Test
    void createsOneBookingPerWeekSharingTheSeries() {
        List<Booking> result = service.execute(command(3));

        assertEquals(3, result.size());
        assertEquals(Instant.parse("2027-01-25T11:00:00Z"), result.get(2).interval().start());
        assertTrue(result.stream().allMatch(b -> b.status() == BookingStatus.CONFIRMED && b.recurring()));
        assertEquals(1, result.stream().map(Booking::seriesId).distinct().count());
    }

    @Test
    void createsBookingsOnEverySelectedDayEveryOtherWeek() {
        // El lugar abre lunes y miércoles; cada 2 semanas, lunes y miércoles, 4 reservas.
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID, List.of(
                new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0)),
                new OpeningSlot(DayOfWeek.WEDNESDAY, LocalTime.of(9, 0), LocalTime.of(20, 0))), List.of()));
        var pattern = new RecurrencePattern(2, java.util.Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), 4, null);

        List<Booking> result = service.execute(new CreateRecurringBookingCommand(7, 1, START, END, "Coro", pattern));

        assertEquals(List.of(Instant.parse("2027-01-11T11:00:00Z"), Instant.parse("2027-01-13T11:00:00Z"),
                        Instant.parse("2027-01-25T11:00:00Z"), Instant.parse("2027-01-27T11:00:00Z")),
                result.stream().map(b -> b.interval().start()).toList());
        assertEquals(1, result.stream().map(Booking::seriesId).distinct().count());
    }

    @Test
    void createsTheSeriesUntilAnEndDate() {
        var pattern = new RecurrencePattern(1, java.util.Set.of(), null, java.time.LocalDate.parse("2027-01-25"));

        List<Booking> result = service.execute(new CreateRecurringBookingCommand(7, 1, START, END, null, pattern));

        assertEquals(3, result.size());
    }

    @Test
    void createsNothingWhenAnyDateIsAlreadyBooked() {
        var second = new TimeInterval(Instant.parse("2027-01-18T11:00:00Z"), Instant.parse("2027-01-18T12:00:00Z"));
        when(bookings.findConfirmedBySpaceBetween(1L, second.start(), second.end()))
                .thenReturn(List.of(Booking.newConfirmed(9, 1, second, null)));

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(3)));

        assertEquals("SERIES_CONFLICT", ex.code());
        assertTrue(ex.getMessage().contains("18/01/2027"));
        verify(bookings, never()).createAllIfAvailable(anyList());
    }

    @Test
    void rejectsWhenAnOccurrenceFallsOnAClosedDayAndSaysWhich() {
        // El lugar solo abre los lunes: la primera ocurrencia es lunes y todas lo son, así que se cierra el horario.
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID,
                List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 30))), List.of()));

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(2)));

        assertEquals(LocationSchedule.OUTSIDE_HOURS, ex.code());
        assertTrue(ex.getMessage().contains("11/01/2027"));
        verify(bookings, never()).createAllIfAvailable(anyList());
    }

    @Test
    void rejectsInvalidNumberOfRepetitions() {
        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(1)));
        assertEquals("INVALID_RECURRENCE", ex.code());
    }

    @Test
    void rejectsUserThatIsNotActive() {
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "p@b.es", "Pep", Role.USER, UserStatus.PENDING)));

        var ex = assertThrows(RuleViolationException.class, () ->
                service.execute(new CreateRecurringBookingCommand(8, 1, START, END, null, 2)));

        assertEquals("USER_NOT_ACTIVE", ex.code());
    }

    @Test
    void aSeriesSendsOneNoticeWithOneEventPerBooking() {
        when(bookings.createAllIfAvailable(anyList())).thenAnswer(inv -> {
            List<Booking> given = inv.getArgument(0);
            return java.util.stream.IntStream.range(0, given.size()).mapToObj(i -> {
                Booking b = given.get(i);
                return new Booking((long) (i + 1), b.userId(), b.spaceId(), b.interval(), b.status(), b.reason(), b.seriesId());
            }).toList();
        });

        service.execute(command(3));

        var sent = enqueued(notifications);
        assertEquals(1, sent.size(), "un solo correo para toda la serie");
        assertEquals(NotificationType.BOOKING_SERIES_CREATED, sent.get(0).type());
        assertEquals(3, sent.get(0).invite().events().size());
        assertEquals(CalendarInvite.Method.REQUEST, sent.get(0).invite().method());
    }

    @Test
    void aRejectedSeriesSendsNothing() {
        doThrow(new RuleViolationException("SLOT_UNAVAILABLE", "x")).when(bookings).createAllIfAvailable(anyList());
        assertThrows(RuleViolationException.class, () -> service.execute(command(3)));
        verifyNoInteractions(notifications);
    }
}
