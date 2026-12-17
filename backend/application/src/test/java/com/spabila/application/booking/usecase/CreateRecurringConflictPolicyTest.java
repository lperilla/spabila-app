package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.PreviewState;
import com.spabila.domain.booking.model.RecurrencePattern;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.error.SeriesUpdateConflictException;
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
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.spabila.application.notification.NotificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class CreateRecurringConflictPolicyTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Instant FIRST = Instant.parse("2027-01-11T11:00:00Z"); // lunes 12:00 Madrid

    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final CreateRecurringBookingService service = new CreateRecurringBookingService(users, spaces, locations,
            schedules, bookings, new BookingPolicy(), Clock.fixed(NOW, ZoneOffset.UTC), directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));
    private final PreviewRecurringBookingService preview = new PreviewRecurringBookingService(users, spaces, locations,
            schedules, bookings, new BookingPolicy(), Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(new Location(1L, "Centro", null, null, MADRID, true)));
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID,
                List.of(new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0))), List.of()));
        when(bookings.findConfirmedBySpaceBetween(anyLong(), any(), any())).thenReturn(List.of());
        when(bookings.createAllIfAvailable(anyList())).thenAnswer(inv -> {
            List<Booking> in = inv.getArgument(0);
            return in.stream().map(b -> new Booking(1L, b.userId(), b.spaceId(), b.interval(), b.status(), b.reason(),
                    b.seriesId())).toList();
        });
    }

    private CreateRecurringBookingCommand command(int occurrences, ConflictPolicy policy) {
        return new CreateRecurringBookingCommand(7, 1, FIRST, FIRST.plusSeconds(3600), "Yoga",
                RecurrencePattern.weekly(occurrences), null, null, policy);
    }

    private void occupy(String start) {
        when(bookings.findConfirmedBySpaceBetween(eq(1L), eq(Instant.parse(start)), any())).thenReturn(List.of(
                new Booking(99L, 8, 1, new TimeInterval(Instant.parse(start), Instant.parse(start).plusSeconds(3600)),
                        BookingStatus.CONFIRMED, "Otra")));
    }

    @Test
    void byDefaultAConflictStopsTheWholeSeries() {
        occupy("2027-01-18T11:00:00Z");

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(4, null)));

        assertEquals("SERIES_CONFLICT", ex.code());
        verify(bookings, never()).createAllIfAvailable(anyList());
    }

    @Test
    void skippingCreatesOnlyTheFreeDatesAndSendsOneNotice() {
        occupy("2027-01-18T11:00:00Z");

        var created = service.execute(command(4, ConflictPolicy.SKIP_CONFLICTS));

        assertEquals(3, created.size());
        assertTrue(created.stream().noneMatch(b -> b.interval().start().equals(Instant.parse("2027-01-18T11:00:00Z"))));
        verify(notifications, times(1)).enqueue(any());
    }

    @Test
    void skippingNeverHidesErrorsThatAffectEveryDate() {
        var tuesday = new CreateRecurringBookingCommand(7, 1, FIRST.plusSeconds(86400), FIRST.plusSeconds(86400 + 3600),
                "Yoga", RecurrencePattern.weekly(3), null, null, ConflictPolicy.SKIP_CONFLICTS);

        var ex = assertThrows(SeriesUpdateConflictException.class, () -> service.execute(tuesday));

        assertTrue(ex.conflicts().stream().allMatch(c -> c.code().equals("OUTSIDE_OPENING_HOURS")));
        verify(bookings, never()).createAllIfAvailable(anyList());
    }

    @Test
    void fewerThanTwoReservationsAfterSkippingIsRejected() {
        occupy("2027-01-18T11:00:00Z");

        var ex = assertThrows(RuleViolationException.class, () -> service.execute(command(2, ConflictPolicy.SKIP_CONFLICTS)));

        assertEquals("INVALID_RECURRENCE", ex.code());
        verify(bookings, never()).createAllIfAvailable(anyList());
    }

    @Test
    void thePreviewMarksEachDateWithoutSavingAnything() {
        occupy("2027-01-18T11:00:00Z");

        var result = preview.execute(command(3, null));

        assertEquals(List.of(PreviewState.CREATE, PreviewState.CONFLICT, PreviewState.CREATE),
                result.items().stream().map(i -> i.state()).toList());
        assertEquals("SLOT_UNAVAILABLE", result.items().get(1).code());
        assertTrue(result.items().get(1).skippable());
        verify(bookings, never()).createAllIfAvailable(anyList());
        verifyNoInteractions(notifications);
    }
}
