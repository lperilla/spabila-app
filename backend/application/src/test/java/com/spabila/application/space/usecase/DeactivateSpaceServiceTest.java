package com.spabila.application.space.usecase;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeactivateSpaceServiceTest {

    private final Instant now = Instant.parse("2030-01-01T09:00:00Z");
    private final SpacePort spaces = mock(SpacePort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final DeactivateSpaceService service = new DeactivateSpaceService(spaces, bookings,
            Clock.fixed(now, ZoneOffset.UTC));
    private final Space space = new Space(3L, 1L, "Sala", null, 10, true, 15);

    @Test
    void deactivatesWhenNoFutureBookings() {
        when(spaces.findById(3L)).thenReturn(Optional.of(space));
        when(bookings.findFutureConfirmedBySpace(3L, now)).thenReturn(List.of());
        when(spaces.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertFalse(service.execute(3L).active());
    }

    @Test
    void rejectsWhenFutureBookingsExist() {
        when(spaces.findById(3L)).thenReturn(Optional.of(space));
        var booking = new Booking(8L, 1L, 3L, new TimeInterval(now.plusSeconds(3600), now.plusSeconds(7200)),
                BookingStatus.CONFIRMED, null);
        when(bookings.findFutureConfirmedBySpace(3L, now)).thenReturn(List.of(booking));

        var ex = assertThrows(AffectsBookingsException.class, () -> service.execute(3L));
        assertEquals(List.of(8L), ex.bookingIds());
        verify(spaces, never()).save(any());
    }

    @Test
    void unknownSpaceIsNotFound() {
        when(spaces.findById(3L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.execute(3L));
    }
}
