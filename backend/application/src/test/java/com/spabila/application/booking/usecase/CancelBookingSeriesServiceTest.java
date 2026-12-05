package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.CancelBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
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
    private final CancelBookingSeriesService service =
            new CancelBookingSeriesService(users, bookings, Clock.fixed(NOW, ZoneOffset.UTC));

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
}
