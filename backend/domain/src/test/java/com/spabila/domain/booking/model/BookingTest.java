package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;

class BookingTest {

    private static Instant at(String time) {
        return Instant.parse("2030-01-01T" + time + ":00Z");
    }

    private Booking booking(String from, String to) {
        return new Booking(1L, 10L, 3L, new TimeInterval(at(from), at(to)), BookingStatus.CONFIRMED, null);
    }

    private String code(Runnable r) {
        return assertThrows(RuleViolationException.class, r::run).code();
    }

    @Test
    void cancelsFutureBooking() {
        assertEquals(BookingStatus.CANCELLED, booking("12:00", "13:00").cancel(at("11:00")).status());
    }

    @Test
    void cannotCancelOnceStartedOrTwice() {
        assertEquals("ALREADY_STARTED", code(() -> booking("12:00", "13:00").cancel(at("12:00"))));
        var cancelled = booking("12:00", "13:00").cancel(at("11:00"));
        assertEquals("NOT_CONFIRMED", code(() -> cancelled.cancel(at("11:30"))));
    }

    @Test
    void finishEndsAtNextQuarterHour() {
        var finished = booking("10:00", "13:00").finish(at("11:07"));
        assertEquals(at("11:15"), finished.interval().end());
        assertEquals(at("10:00"), finished.interval().start());
    }

    @Test
    void finishRightAtStartKeepsMinimumQuarterHour() {
        assertEquals(at("10:15"), booking("10:00", "13:00").finish(at("10:00")).interval().end());
    }

    @Test
    void finishFailsWhenNotInProgressOrAlmostOver() {
        assertEquals("NOT_IN_PROGRESS", code(() -> booking("12:00", "13:00").finish(at("11:00"))));
        assertEquals("NOT_IN_PROGRESS", code(() -> booking("10:00", "11:00").finish(at("11:00"))));
        assertEquals("ALREADY_ENDING", code(() -> booking("10:00", "11:00").finish(at("10:50"))));
    }

    @Test
    void extendMovesEndOnlyForwardAndAligned() {
        assertEquals(at("12:00"), booking("10:00", "11:00").extend(at("12:00"), at("10:30")).interval().end());
        assertEquals("NOT_LATER", code(() -> booking("10:00", "11:00").extend(at("11:00"), at("10:30"))));
        assertEquals("NOT_ALIGNED", code(() -> booking("10:00", "11:00").extend(at("11:10"), at("10:30"))));
        assertEquals("NOT_IN_PROGRESS", code(() -> booking("10:00", "11:00").extend(at("12:00"), at("09:00"))));
    }

    @Test
    void restyleChangesOnlyReasonColorAndEmojiOfAFutureBooking() {
        Booking original = booking("10:00", "11:00");

        Booking restyled = original.restyle("Yoga", "teal", "🧘", at("09:00"));

        assertEquals(original.interval(), restyled.interval());
        assertEquals(original.spaceId(), restyled.spaceId());
        assertEquals(original.seriesId(), restyled.seriesId());
        assertEquals("Yoga", restyled.reason());
        assertEquals("teal", restyled.color());
        assertEquals("🧘", restyled.emoji());
        assertEquals("ALREADY_STARTED", code(() -> original.restyle("X", null, null, at("10:30"))));
        assertEquals("INVALID_COLOR", code(() -> original.restyle("X", "#ff0000", null, at("09:00"))));
    }

    @Test
    void cannotExtendOrFinishOnceTheBookingHasEnded() {
        assertEquals("NOT_IN_PROGRESS", code(() -> booking("10:00", "11:00").extend(at("13:00"), at("11:00"))));
        assertEquals("NOT_IN_PROGRESS", code(() -> booking("10:00", "11:00").extend(at("13:00"), at("12:00"))));
        assertEquals("NOT_IN_PROGRESS", code(() -> booking("10:00", "11:00").finish(at("12:00"))));
    }

    @Test
    void onlyOwnerOrAdminCanManage() {
        var b = booking("10:00", "11:00");
        b.requireManagedBy(new User(10L, "a@a.es", "A", Role.USER, UserStatus.ACTIVE));
        b.requireManagedBy(new User(99L, "z@a.es", "Z", Role.ADMIN, UserStatus.ACTIVE));
        assertEquals("NOT_OWNER", code(() -> b.requireManagedBy(new User(11L, "b@a.es", "B", Role.USER, UserStatus.ACTIVE))));
    }

    @Test
    void reschedulesFutureBookingKeepingIdOwnerAndSeries() {
        var inSeries = new Booking(1L, 10L, 3L, new TimeInterval(at("12:00"), at("13:00")),
                BookingStatus.CONFIRMED, "Antes", "serie-1");

        var moved = inSeries.reschedule(4L, new TimeInterval(at("15:00"), at("16:00")), "Después", at("11:00"));

        assertEquals(1L, moved.id());
        assertEquals(10L, moved.userId());
        assertEquals(4L, moved.spaceId());
        assertEquals(new TimeInterval(at("15:00"), at("16:00")), moved.interval());
        assertEquals("Después", moved.reason());
        assertEquals("serie-1", moved.seriesId());
    }

    @Test
    void cannotRescheduleOnceStartedOrCancelled() {
        var target = new TimeInterval(at("15:00"), at("16:00"));
        assertEquals("ALREADY_STARTED", code(() -> booking("12:00", "13:00").reschedule(3L, target, null, at("12:00"))));
        var cancelled = booking("12:00", "13:00").cancel(at("11:00"));
        assertEquals("NOT_CONFIRMED", code(() -> cancelled.reschedule(3L, target, null, at("11:30"))));
    }
}
