package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.model.BookingStatusFilter;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SearchMyBookingsServiceTest {

    private static final Instant NOW = Instant.parse("2030-01-10T12:00:00Z");

    private final BookingPort bookings = mock(BookingPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final SearchMyBookingsService service =
            new SearchMyBookingsService(bookings, spaces, locations, Clock.fixed(NOW, ZoneOffset.UTC));

    private final Space sala1 = new Space(5L, 1L, "Sala 1", null, 4, true, 15);
    private final Space sala2 = new Space(6L, 2L, "Sala 2", null, 4, true, 15);

    private static BookingSearchCriteria criteria(Set<Long> spaceIds) {
        return new BookingSearchCriteria(spaceIds, null, null, BookingStatusFilter.ALL, null, null, false, 1, 10);
    }

    @BeforeEach
    void setUp() {
        when(locations.findAll()).thenReturn(List.of(
                new Location(1L, "Sede", null, null, ZoneId.of("Europe/Madrid"), true),
                new Location(2L, "Anexo", null, null, ZoneId.of("UTC"), true)));
        when(spaces.findAll()).thenReturn(List.of(sala1, sala2));
        when(spaces.findAllByIds(any())).thenReturn(List.of(sala1, sala2));
    }

    @Test
    void enrichesTheFoundPageKeepingThePagination() {
        var found = new Booking(1L, 10L, 5L, new TimeInterval(NOW.minusSeconds(7200), NOW.minusSeconds(3600)),
                BookingStatus.CANCELLED, "Coro", "serie-1");
        when(bookings.search(eq(10L), any(), eq(NOW))).thenReturn(new PageResult<>(List.of(found), 1, 10, 11));

        var result = service.execute(new SearchMyBookingsQuery(10L, null, criteria(Set.of())));

        assertEquals(1, result.page());
        assertEquals(11, result.total());
        var b = result.items().get(0);
        assertEquals("Sala 1", b.spaceName());
        assertEquals(1L, b.locationId());
        assertEquals("Sede", b.locationName());
        assertEquals(ZoneId.of("Europe/Madrid"), b.timezone());
        assertEquals(BookingStatus.CANCELLED, b.status());
        assertTrue(b.recurring());
    }

    @Test
    void locationFilterBecomesTheSpacesOfThatLocation() {
        when(bookings.search(anyLong(), any(), any())).thenReturn(new PageResult<>(List.of(), 1, 10, 0));

        service.execute(new SearchMyBookingsQuery(10L, 2L, criteria(Set.of())));

        var captor = ArgumentCaptor.forClass(BookingSearchCriteria.class);
        verify(bookings).search(eq(10L), captor.capture(), eq(NOW));
        assertEquals(Set.of(6L), captor.getValue().spaceIds());
    }

    @Test
    void locationAndSpaceFiltersAreIntersected() {
        when(bookings.search(anyLong(), any(), any())).thenReturn(new PageResult<>(List.of(), 1, 10, 0));

        service.execute(new SearchMyBookingsQuery(10L, 1L, criteria(Set.of(5L, 6L))));

        var captor = ArgumentCaptor.forClass(BookingSearchCriteria.class);
        verify(bookings).search(eq(10L), captor.capture(), any());
        assertEquals(Set.of(5L), captor.getValue().spaceIds());
    }

    @Test
    void aSpaceOutsideTheLocationReturnsAnEmptyPageWithoutQuerying() {
        var result = service.execute(new SearchMyBookingsQuery(10L, 1L, criteria(Set.of(6L))));

        assertTrue(result.items().isEmpty());
        assertEquals(0, result.total());
        assertEquals(1, result.page());
        verify(bookings, never()).search(anyLong(), any(), any());
    }
}
