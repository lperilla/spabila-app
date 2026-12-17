package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatusFilter;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListMyBookingSpacesServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private final BookingPort bookings = mock(BookingPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final ListMyBookingSpacesService service =
            new ListMyBookingSpacesService(bookings, spaces, locations, Clock.fixed(NOW, ZoneOffset.UTC));

    private SearchMyBookingsQuery query() {
        return new SearchMyBookingsQuery(7, null, new BookingSearchCriteria(Set.of(), null, null,
                BookingStatusFilter.UPCOMING, null, null, false, 0, 1));
    }

    @Test
    void returnsDistinctSpacesOfTheUsersBookingsSortedByLocationAndName() {
        when(bookings.findSpaceIds(eq(7L), any(), eq(NOW))).thenReturn(Set.of(1L, 2L, 3L));
        when(spaces.findAllByIds(Set.of(1L, 2L, 3L))).thenReturn(List.of(
                new Space(1L, 10L, "Zeta", null, 5, true, 30), new Space(2L, 20L, "Alfa", null, 5, true, 30),
                new Space(3L, 10L, "Beta", null, 5, true, 30)));
        when(locations.findAll()).thenReturn(List.of(
                new Location(10L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true),
                new Location(20L, "Anexo", null, null, ZoneId.of("Europe/Madrid"), true)));

        var result = service.execute(query());

        assertEquals(List.of("Alfa", "Beta", "Zeta"), result.stream().map(s -> s.spaceName()).toList());
        assertEquals("Anexo", result.get(0).locationName());
    }

    @Test
    void noBookingsMeansNoSpaces() {
        when(bookings.findSpaceIds(anyLong(), any(), any())).thenReturn(Set.of());

        assertTrue(service.execute(query()).isEmpty());
        verifyNoInteractions(spaces);
    }
}
