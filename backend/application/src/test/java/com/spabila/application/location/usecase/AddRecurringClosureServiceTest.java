package com.spabila.application.location.usecase;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.command.AddRecurringClosureCommand;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.location.port.out.RecurringClosurePort;
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.vo.TimeInterval;
import java.time.*;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AddRecurringClosureServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private final Instant now = Instant.parse("2030-01-01T09:00:00Z");
    private final LocationSchedulePort schedules = mock(LocationSchedulePort.class);
    private final RecurringClosurePort closures = mock(RecurringClosurePort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final AddRecurringClosureService service = new AddRecurringClosureService(schedules, closures, bookings,
            Clock.fixed(now, ZoneOffset.UTC));

    private AddRecurringClosureCommand lunch(LocalDate until) {
        return new AddRecurringClosureCommand(1L, Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                LocalTime.of(13, 30), LocalTime.of(15, 30), null, until, "  Comida ");
    }

    private void openEveryDay() {
        var slots = Arrays.stream(DayOfWeek.values())
                .map(d -> new OpeningSlot(d, LocalTime.of(8, 0), LocalTime.of(22, 0))).toList();
        when(schedules.load(1L)).thenReturn(new LocationSchedule(MADRID, slots, List.of()));
        when(closures.add(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void guardaElCierreSiNoAfectaANingunaReserva() {
        openEveryDay();
        when(bookings.findFutureConfirmedByLocation(anyLong(), any())).thenReturn(List.of());

        RecurringClosure result = service.execute(lunch(null));

        assertEquals("Comida", result.reason());
        assertEquals(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), result.days());
        verify(closures).add(any());
    }

    @Test
    void rechazaElCierreSiHayReservasEnEsaFranja() {
        openEveryDay();
        // 2030-01-05 es sábado; 13:00-14:00 UTC = 14:00-15:00 en Madrid, dentro del cierre.
        var booking = new Booking(77L, 5L, 9L,
                new TimeInterval(Instant.parse("2030-01-05T13:00:00Z"), Instant.parse("2030-01-05T14:00:00Z")),
                BookingStatus.CONFIRMED, null);
        when(bookings.findFutureConfirmedByLocation(anyLong(), any())).thenReturn(List.of(booking));

        var ex = assertThrows(AffectsBookingsException.class, () -> service.execute(lunch(null)));

        assertEquals(List.of(77L), ex.bookingIds());
        verify(closures, never()).add(any());
    }

    @Test
    void rechazaUnCierreQueYaTermino() {
        openEveryDay();

        assertThrows(IllegalArgumentException.class, () -> service.execute(lunch(LocalDate.parse("2029-12-31"))));
        verify(closures, never()).add(any());
    }
}
