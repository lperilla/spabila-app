package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.SearchBookingsQuery;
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
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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

class SearchBookingsServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private final BookingPort bookings = mock(BookingPort.class);
    private final UserPort users = mock(UserPort.class);
    private final SpacePort spaces = mock(SpacePort.class);
    private final LocationPort locations = mock(LocationPort.class);
    private final SearchBookingsService service =
            new SearchBookingsService(bookings, users, spaces, locations, Clock.fixed(NOW, ZoneOffset.UTC));

    private static BookingSearchCriteria criteria() {
        return new BookingSearchCriteria(Set.of(), null, null, BookingStatusFilter.UPCOMING, null, null, false, 0, 10);
    }

    @Test
    void devuelveLaPaginaConPersonaSalaYLugar() {
        var booking = new Booking(5L, 7L, 1L, new TimeInterval(NOW.plusSeconds(3600), NOW.plusSeconds(7200)),
                BookingStatus.CONFIRMED, "Yoga");
        when(bookings.searchAll(any(), eq(NOW))).thenReturn(new PageResult<>(List.of(booking), 0, 10, 31));
        when(users.findAllByIds(Set.of(7L))).thenReturn(List.of(new User(7L, "a@b.c", "Ana", Role.USER,
                UserStatus.ACTIVE, null, null, false, null)));
        when(spaces.findAllByIds(Set.of(1L))).thenReturn(List.of(new Space(1L, 10L, "Sala", null, 5, true, 30)));
        when(locations.findAll()).thenReturn(List.of(
                new Location(10L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true)));

        var result = service.execute(new SearchBookingsQuery(null, criteria()));

        assertEquals(31, result.total());
        assertEquals("Ana", result.items().get(0).userName());
        assertEquals("Sala", result.items().get(0).spaceName());
        assertEquals("Templo", result.items().get(0).locationName());
    }

    @Test
    void elFiltroDeLugarLimitaLaBusquedaASusSalas() {
        when(spaces.findAll()).thenReturn(List.of(new Space(1L, 10L, "A", null, 5, true, 30),
                new Space(2L, 20L, "B", null, 5, true, 30)));
        when(bookings.searchAll(any(), any())).thenReturn(new PageResult<>(List.of(), 0, 10, 0));
        when(locations.findAll()).thenReturn(List.of());

        service.execute(new SearchBookingsQuery(10L, criteria()));

        var captor = ArgumentCaptor.forClass(BookingSearchCriteria.class);
        verify(bookings).searchAll(captor.capture(), any());
        assertEquals(Set.of(1L), captor.getValue().spaceIds());
    }

    @Test
    void unLugarSinSalasNoConsultaReservas() {
        when(spaces.findAll()).thenReturn(List.of());

        var result = service.execute(new SearchBookingsQuery(99L, criteria()));

        assertTrue(result.items().isEmpty());
        verifyNoInteractions(bookings);
    }
}
