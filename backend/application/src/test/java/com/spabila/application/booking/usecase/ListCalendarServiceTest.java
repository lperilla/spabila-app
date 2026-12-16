package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.ListCalendarQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListCalendarServiceTest {

    private final Instant from = Instant.parse("2030-01-07T00:00:00Z");
    private final Instant to = Instant.parse("2030-01-14T00:00:00Z");
    private final UserPort users = mock(UserPort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final ListCalendarService service = new ListCalendarService(bookings, users);

    private Booking booking(long id, long userId, long spaceId) {
        return new Booking(id, userId, spaceId, new TimeInterval(from.plusSeconds(36000), from.plusSeconds(39600)),
                BookingStatus.CONFIRMED, "Coro", null, userId == 11 ? "teal" : null, userId == 11 ? "🎵" : null);
    }

    @BeforeEach
    void setUp() {
        when(users.findById(10L)).thenReturn(Optional.of(new User(10L, "a@a.es", "A", Role.USER, UserStatus.ACTIVE)));
        when(users.findById(99L)).thenReturn(Optional.of(new User(99L, "z@a.es", "Z", Role.ADMIN, UserStatus.ACTIVE)));
        when(users.findAllByIds(any())).thenReturn(List.of(
                new User(10L, "a@a.es", "Ana López", Role.USER, UserStatus.ACTIVE),
                new User(11L, "b@a.es", "Bea Ruiz", Role.USER, UserStatus.ACTIVE)));
        when(bookings.findConfirmedByLocationBetween(1L, from, to))
                .thenReturn(List.of(booking(1, 10, 5), booking(2, 11, 6)));
        when(bookings.findConfirmedBySpaceBetween(6L, from, to)).thenReturn(List.of(booking(2, 11, 6)));
    }

    @Test
    void everyoneSeesReasonColorAndEmojiButOnlyTheOwnerGetsTheId() {
        var entries = service.execute(new ListCalendarQuery(10L, 1L, null, from, to));

        assertEquals(2, entries.size());
        assertTrue(entries.get(0).manageable());
        assertEquals(1L, entries.get(0).bookingId());
        assertEquals("Coro", entries.get(0).reason());
        assertFalse(entries.get(1).manageable());
        assertNull(entries.get(1).bookingId());
        assertEquals("Coro", entries.get(1).reason());
        assertEquals("teal", entries.get(1).color());
        assertEquals("🎵", entries.get(1).emoji());
        assertNull(entries.get(0).color());
        assertNull(entries.get(0).emoji());
    }

    @Test
    void everyoneSeesWhoBookedButOnlyTheName() {
        var entries = service.execute(new ListCalendarQuery(10L, 1L, null, from, to));
        assertEquals("Ana López", entries.get(0).bookedBy());
        assertEquals("Bea Ruiz", entries.get(1).bookedBy());
    }

    @Test
    void adminCanManageEverything() {
        var entries = service.execute(new ListCalendarQuery(99L, 1L, null, from, to));
        assertTrue(entries.stream().allMatch(e -> e.manageable() && e.bookingId() != null));
    }

    @Test
    void filtersBySpaceWhenGiven() {
        var entries = service.execute(new ListCalendarQuery(10L, 1L, 6L, from, to));
        assertEquals(1, entries.size());
        assertEquals(6L, entries.get(0).spaceId());
        verify(bookings, never()).findConfirmedByLocationBetween(anyLong(), any(), any());
    }

    @Test
    void rejectsInvalidOrHugeRanges() {
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new ListCalendarQuery(10L, 1L, null, to, from)));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new ListCalendarQuery(10L, 1L, null, from, from.plusSeconds(86400L * 60))));
    }
}
