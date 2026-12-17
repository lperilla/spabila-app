package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.model.EditScope;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.shared.error.NotFoundException;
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

class UpdateBookingSeriesServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final UpdateBookingSeriesService service = new UpdateBookingSeriesService(users, spaces, locations,
            schedules, bookings, new BookingPolicy(), Clock.fixed(NOW, ZoneOffset.UTC), directUnitOfWork(),
            bookingNotifier(users, spaces, locations, notifications, Clock.fixed(NOW, ZoneOffset.UTC)));

    // Lunes 11, 18 y 25 de enero y 1 de febrero de 2027, 12:00-13:00 Madrid.
    private static Booking occurrence(long id, String start) {
        Instant s = Instant.parse(start);
        return new Booking(id, 7, 1, new TimeInterval(s, s.plusSeconds(3600)), BookingStatus.CONFIRMED, "Antiguo", "s1");
    }

    private final Booking past = occurrence(1, "2027-01-04T11:00:00Z");
    private final Booking second = occurrence(2, "2027-01-11T11:00:00Z");
    private final Booking third = occurrence(3, "2027-01-18T11:00:00Z");
    private final Booking fourth = occurrence(4, "2027-01-25T11:00:00Z");

    @BeforeEach
    void setUp() {
        when(users.findById(7L)).thenReturn(Optional.of(new User(7L, "a@b.es", "Ana", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(8L)).thenReturn(Optional.of(new User(8L, "o@b.es", "Otro", Role.USER, UserStatus.ACTIVE)));
        when(spaces.findById(1L)).thenReturn(Optional.of(new Space(1L, 1L, "Sala", null, 10, true, 15)));
        when(spaces.findById(2L)).thenReturn(Optional.of(new Space(2L, 1L, "Sala 2", null, 10, true, 15)));
        when(locations.findById(1L)).thenReturn(Optional.of(new Location(1L, "Centro", null, null, MADRID, true)));
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID, List.of(
                new OpeningSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0)),
                new OpeningSlot(DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(20, 0))), List.of()));
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(past, second, third, fourth));
        when(bookings.updateAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(bookings.findConfirmedBySpaceBetween(anyLong(), any(), any())).thenReturn(List.of());
        for (Booking b : List.of(past, second, third, fourth)) {
            when(bookings.findById(b.id())).thenReturn(Optional.of(b));
        }
    }

    /** Mueve la reserva a las 15:00-16:00 de Madrid del mismo día (14:00Z) con otro motivo. */
    private UpdateBookingSeriesCommand later(long actor, long id, EditScope scope, Booking target) {
        Instant s = target.interval().start().plusSeconds(3 * 3600);
        return new UpdateBookingSeriesCommand(actor, id, scope, 1, s, s.plusSeconds(3600), "Nuevo", null, null);
    }

    private List<Long> ids(List<Booking> list) {
        return list.stream().map(Booking::id).toList();
    }

    @Test
    void thisOccurrenceChangesOnlyTheSelectedOne() {
        var result = service.execute(later(7, 3, EditScope.THIS_OCCURRENCE, third));

        assertEquals(List.of(3L), ids(result));
        assertEquals("Nuevo", result.get(0).reason());
        assertEquals("s1", result.get(0).seriesId());
        verify(bookings).updateAll(argThat(l -> l.size() == 1));
    }

    @Test
    void thisAndFollowingKeepsThePreviousOnesIntact() {
        var result = service.execute(later(7, 3, EditScope.THIS_AND_FOLLOWING, third));

        assertEquals(List.of(3L, 4L), ids(result));
        assertEquals(Instant.parse("2027-01-25T14:00:00Z"), result.get(1).interval().start());
        assertTrue(result.stream().allMatch(b -> "Nuevo".equals(b.reason())));
    }

    @Test
    void entireSeriesChangesEveryOccurrenceThatHasNotStarted() {
        var result = service.execute(later(7, 3, EditScope.ENTIRE_SERIES, third));

        // La primera ya empezó (histórico): no se toca.
        assertEquals(List.of(2L, 3L, 4L), ids(result));
        verify(notifications, times(1)).enqueue(any());
    }

    @Test
    void entireSeriesFromTheFirstAndLastOccurrence() {
        assertEquals(List.of(2L, 3L, 4L), ids(service.execute(later(7, 2, EditScope.ENTIRE_SERIES, second))));
        assertEquals(List.of(4L), ids(service.execute(later(7, 4, EditScope.THIS_AND_FOLLOWING, fourth))));
    }

    @Test
    void aSeriesWithASingleOccurrenceWorksForEveryScope() {
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(second));
        for (EditScope scope : EditScope.values()) {
            assertEquals(List.of(2L), ids(service.execute(later(7, 2, scope, second))));
        }
    }

    @Test
    void shiftingTheDayKeepsTheRelativeOffsets() {
        // Lunes → martes: cada ocurrencia pasa de lunes a martes, no todas a la misma fecha.
        Instant s = second.interval().start().plusSeconds(24 * 3600);
        var result = service.execute(new UpdateBookingSeriesCommand(7, 2, EditScope.THIS_AND_FOLLOWING, 1, s,
                s.plusSeconds(3600), "Antiguo", null, null));

        assertEquals(List.of("2027-01-12T11:00:00Z", "2027-01-19T11:00:00Z", "2027-01-26T11:00:00Z"),
                result.stream().map(b -> b.interval().start().toString()).toList());
    }

    @Test
    void onlyEditedFieldsAreApplied() {
        // Una ocurrencia ya tenía otro motivo y otra sala: si solo se cambia la hora, los conserva.
        Booking custom = new Booking(4L, 7, 2, fourth.interval(), BookingStatus.CONFIRMED, "Especial", "s1");
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(second, third, custom));
        Instant s = second.interval().start().plusSeconds(3600);

        var result = service.execute(new UpdateBookingSeriesCommand(7, 2, EditScope.ENTIRE_SERIES, 1, s,
                s.plusSeconds(3600), "Antiguo", null, null));

        Booking changed = result.stream().filter(b -> b.id() == 4L).findFirst().orElseThrow();
        assertEquals("Especial", changed.reason());
        assertEquals(2L, changed.spaceId());
        assertEquals(Instant.parse("2027-01-25T12:00:00Z"), changed.interval().start());
    }

    @Test
    void localTimeIsKeptAcrossADaylightSavingChange() {
        // 29 de marzo de 2027: Madrid pasa a horario de verano. 12:00 locales = 11:00Z antes y 10:00Z después.
        Booking before = occurrence(2, "2027-03-22T11:00:00Z");
        Booking after = occurrence(3, "2027-03-29T10:00:00Z");
        when(bookings.findConfirmedBySeries("s1")).thenReturn(List.of(before, after));
        when(bookings.findById(2L)).thenReturn(Optional.of(before));
        Instant s = before.interval().start().plusSeconds(3600); // 13:00 locales

        var result = service.execute(new UpdateBookingSeriesCommand(7, 2, EditScope.ENTIRE_SERIES, 1, s,
                s.plusSeconds(3600), "Antiguo", null, null));

        assertEquals(Instant.parse("2027-03-22T12:00:00Z"), result.get(0).interval().start());
        assertEquals(Instant.parse("2027-03-29T11:00:00Z"), result.get(1).interval().start());
    }

    @Test
    void aConflictInAnAffectedOccurrencePersistsNothingAndNamesIt() {
        when(bookings.findConfirmedBySpaceBetween(eq(1L), eq(Instant.parse("2027-01-25T14:00:00Z")), any()))
                .thenReturn(List.of(occurrence(99, "2027-01-25T14:00:00Z")));

        var ex = assertThrows(SeriesUpdateConflictException.class,
                () -> service.execute(later(7, 3, EditScope.THIS_AND_FOLLOWING, third)));

        assertEquals(List.of(4L), ex.conflicts().stream().map(c -> c.bookingId()).toList());
        assertEquals("SLOT_UNAVAILABLE", ex.conflicts().get(0).code());
        verify(bookings, never()).updateAll(anyList());
        verifyNoInteractions(notifications);
    }

    @Test
    void anOccurrenceOutsideOpeningHoursIsAConflict() {
        // El 25 de enero a las 22:00 locales el sitio está cerrado.
        Instant s = Instant.parse("2027-01-18T21:00:00Z");

        var ex = assertThrows(SeriesUpdateConflictException.class,
                () -> service.execute(new UpdateBookingSeriesCommand(7, 3, EditScope.THIS_AND_FOLLOWING, 1, s,
                        s.plusSeconds(3600), "X", null, null)));

        assertEquals(2, ex.conflicts().size());
        assertEquals("OUTSIDE_OPENING_HOURS", ex.conflicts().get(0).code());
        verify(bookings, never()).updateAll(anyList());
    }

    @Test
    void theOccurrencesOfTheSeriesDoNotCollideWithEachOther() {
        // Mover toda la serie 7 días hacia delante ocupa el hueco que dejaba la siguiente: no es un choque.
        when(bookings.findConfirmedBySpaceBetween(eq(1L), any(), any())).thenAnswer(inv -> {
            Instant from = inv.getArgument(1);
            return List.of(second, third, fourth).stream().filter(b -> b.interval().start().equals(from)).toList();
        });
        Instant s = second.interval().start().plusSeconds(7 * 24 * 3600);

        var result = service.execute(new UpdateBookingSeriesCommand(7, 2, EditScope.ENTIRE_SERIES, 1, s,
                s.plusSeconds(3600), "Antiguo", null, null));

        assertEquals(List.of(2L, 3L, 4L), ids(result));
    }

    @Test
    void movingForwardSavesTheLastOccurrenceFirst() {
        Instant s = second.interval().start().plusSeconds(24 * 3600);
        service.execute(new UpdateBookingSeriesCommand(7, 2, EditScope.ENTIRE_SERIES, 1, s, s.plusSeconds(3600),
                "Antiguo", null, null));

        verify(bookings).updateAll(argThat(l -> ((List<Booking>) l).get(0).id() == 4L));
    }

    @Test
    void aNonRecurringBookingCanOnlyUseThisOccurrence() {
        Booking single = new Booking(5L, 7, 1, second.interval(), BookingStatus.CONFIRMED, "Suelta");
        when(bookings.findById(5L)).thenReturn(Optional.of(single));

        assertEquals(List.of(5L), ids(service.execute(later(7, 5, EditScope.THIS_OCCURRENCE, single))));
        for (EditScope scope : List.of(EditScope.THIS_AND_FOLLOWING, EditScope.ENTIRE_SERIES)) {
            var ex = assertThrows(RuleViolationException.class, () -> service.execute(later(7, 5, scope, single)));
            assertEquals("NOT_RECURRING", ex.code());
        }
    }

    @Test
    void aMissingScopeIsRejected() {
        var ex = assertThrows(RuleViolationException.class, () -> service.execute(later(7, 3, null, third)));

        assertEquals("INVALID_SCOPE", ex.code());
        verifyNoInteractions(bookings);
    }

    @Test
    void rejectsSomeoneElsesSeriesAndUnknownBookings() {
        assertEquals("NOT_OWNER", assertThrows(RuleViolationException.class,
                () -> service.execute(later(8, 3, EditScope.ENTIRE_SERIES, third))).code());
        when(bookings.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.execute(new UpdateBookingSeriesCommand(7, 404, EditScope.ENTIRE_SERIES, 1,
                        NOW.plusSeconds(86400), NOW.plusSeconds(90000), null, null, null)));
        verify(bookings, never()).updateAll(anyList());
    }

    @Test
    void theSelectedOccurrenceMustNotHaveStarted() {
        var ex = assertThrows(SeriesUpdateConflictException.class,
                () -> service.execute(later(7, 1, EditScope.THIS_AND_FOLLOWING, past)));

        assertEquals("ALREADY_STARTED", ex.conflicts().get(0).code());
        verify(bookings, never()).updateAll(anyList());
    }
}
