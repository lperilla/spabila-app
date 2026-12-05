package com.spabila.application.location.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.command.AddClosureCommand;
import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.out.ClosurePort;
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class AddClosureServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private final Instant now = Instant.parse("2030-01-01T09:00:00Z");
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final ClosurePort closures = mock(ClosurePort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final AddClosureService service = new AddClosureService(schedules, closures, bookings,
            Clock.fixed(now, ZoneOffset.UTC));

    private final Instant start = Instant.parse("2030-01-03T00:00:00Z");
    private final Instant end = Instant.parse("2030-01-04T00:00:00Z");

    private void openEveryDay() {
        var slots = java.util.Arrays.stream(DayOfWeek.values())
                .map(d -> new OpeningSlot(d, LocalTime.of(8, 0), LocalTime.of(22, 0))).toList();
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID, slots, List.of()));
        when(closures.add(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void addsClosureWhenNoBookingIsAffected() {
        openEveryDay();
        when(bookings.findFutureConfirmedByLocation(anyLong(), any())).thenReturn(List.of());

        Closure result = service.execute(new AddClosureCommand(1L, start, end, "  Obras "));

        assertEquals("Obras", result.reason());
        verify(closures).add(any());
    }

    @Test
    void rejectsClosureThatCoversFutureBookings() {
        openEveryDay();
        var booking = new Booking(77L, 5L, 9L,
                new TimeInterval(Instant.parse("2030-01-03T10:00:00Z"), Instant.parse("2030-01-03T11:00:00Z")),
                com.spabila.domain.booking.model.BookingStatus.CONFIRMED, null);
        when(bookings.findFutureConfirmedByLocation(anyLong(), any())).thenReturn(List.of(booking));

        var ex = assertThrows(AffectsBookingsException.class,
                () -> service.execute(new AddClosureCommand(1L, start, end, null)));

        assertEquals(List.of(77L), ex.bookingIds());
        verify(closures, never()).add(any());
    }

    @Test
    void rejectsClosureAlreadyOver() {
        assertThrows(IllegalArgumentException.class, () -> service.execute(new AddClosureCommand(1L,
                Instant.parse("2029-12-30T00:00:00Z"), Instant.parse("2029-12-31T00:00:00Z"), null)));
        verifyNoInteractions(closures);
    }
}
