package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BookingSearchCriteriaTest {

    private static final Instant NOW = Instant.parse("2030-01-10T12:00:00Z");

    private static BookingSearchCriteria criteria(Instant from, Instant to, int page, int size, String text) {
        return new BookingSearchCriteria(null, from, to, null, null, text, false, page, size);
    }

    private static String code(Runnable r) {
        return assertThrows(RuleViolationException.class, r::run).code();
    }

    private static Booking booking(String from, String to, BookingStatus status) {
        return new Booking(1L, 1L, 1L, new TimeInterval(Instant.parse(from), Instant.parse(to)), status, null);
    }

    @Test
    void appliesDefaultsAndNormalizesText() {
        var c = criteria(null, null, 0, 10, "  coro ");

        assertEquals(BookingStatusFilter.UPCOMING, c.status());
        assertEquals(Set.of(), c.spaceIds());
        assertEquals("coro", c.text());
        assertNull(criteria(null, null, 0, 10, "   ").text());
    }

    @Test
    void rejectsInvalidPaging() {
        assertEquals("INVALID_SEARCH", code(() -> criteria(null, null, -1, 10, null)));
        assertEquals("INVALID_SEARCH", code(() -> criteria(null, null, 0, 0, null)));
        assertEquals("INVALID_SEARCH", code(() -> criteria(null, null, 0, BookingSearchCriteria.MAX_SIZE + 1, null)));
        assertDoesNotThrow(() -> criteria(null, null, 0, BookingSearchCriteria.MAX_SIZE, null));
    }

    @Test
    void rejectsEmptyOrInvertedRangeAndLongText() {
        assertEquals("INVALID_SEARCH", code(() -> criteria(NOW, NOW, 0, 10, null)));
        assertEquals("INVALID_SEARCH", code(() -> criteria(NOW.plusSeconds(1), NOW, 0, 10, null)));
        assertEquals("INVALID_SEARCH", code(() -> criteria(null, null, 0, 10, "x".repeat(101))));
        assertDoesNotThrow(() -> criteria(NOW, NOW.plusSeconds(1), 0, 10, null));
    }

    @Test
    void withSpaceIdsKeepsTheOtherFilters() {
        var c = new BookingSearchCriteria(Set.of(1L), NOW, null, BookingStatusFilter.PAST, true, "a", true, 2, 25)
                .withSpaceIds(Set.of(9L));

        assertEquals(Set.of(9L), c.spaceIds());
        assertEquals(BookingStatusFilter.PAST, c.status());
        assertEquals(2, c.page());
        assertTrue(c.newestFirst());
    }

    @Test
    void statusFilterSeparatesUpcomingPastAndCancelled() {
        var upcoming = booking("2030-01-10T13:00:00Z", "2030-01-10T14:00:00Z", BookingStatus.CONFIRMED);
        var inProgress = booking("2030-01-10T11:00:00Z", "2030-01-10T13:00:00Z", BookingStatus.CONFIRMED);
        var endedNow = booking("2030-01-10T11:00:00Z", "2030-01-10T12:00:00Z", BookingStatus.CONFIRMED);
        var cancelled = booking("2030-01-10T13:00:00Z", "2030-01-10T14:00:00Z", BookingStatus.CANCELLED);

        assertTrue(BookingStatusFilter.UPCOMING.matches(upcoming, NOW));
        assertTrue(BookingStatusFilter.UPCOMING.matches(inProgress, NOW));
        assertFalse(BookingStatusFilter.UPCOMING.matches(endedNow, NOW));
        assertTrue(BookingStatusFilter.PAST.matches(endedNow, NOW));
        assertFalse(BookingStatusFilter.PAST.matches(upcoming, NOW));
        assertTrue(BookingStatusFilter.CANCELLED.matches(cancelled, NOW));
        assertFalse(BookingStatusFilter.CANCELLED.matches(upcoming, NOW));
        assertFalse(BookingStatusFilter.UPCOMING.matches(cancelled, NOW));
        assertTrue(BookingStatusFilter.ALL.matches(cancelled, NOW));
    }

    @Test
    void pageResultMapsItemsKeepingThePagination() {
        var mapped = new PageResult<>(List.of(1, 2), 3, 2, 8).map(n -> "n" + n);

        assertEquals(List.of("n1", "n2"), mapped.items());
        assertEquals(3, mapped.page());
        assertEquals(8, mapped.total());
    }
}
