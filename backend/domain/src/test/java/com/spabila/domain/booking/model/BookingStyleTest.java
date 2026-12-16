package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class BookingStyleTest {

    private static Instant at(String time) {
        return Instant.parse("2030-01-01T" + time + ":00Z");
    }

    private Booking styled(String color, String emoji) {
        return new Booking(1L, 10L, 3L, new TimeInterval(at("12:00"), at("13:00")), BookingStatus.CONFIRMED, "Coro",
                null, color, emoji);
    }

    @Test
    void aBookingWithoutStyleKeepsNullColorAndEmoji() {
        var booking = new Booking(1L, 10L, 3L, new TimeInterval(at("12:00"), at("13:00")), BookingStatus.CONFIRMED, null);
        assertNull(booking.color());
        assertNull(booking.emoji());
    }

    @Test
    void blankValuesAreNormalizedToNull() {
        var booking = styled(" ", "");
        assertNull(booking.color());
        assertNull(booking.emoji());
    }

    @ParameterizedTest
    @ValueSource(strings = {"rose", "orange", "amber", "lime", "emerald", "teal", "sky", "indigo", "violet", "slate"})
    void everyPaletteColorIsAccepted(String color) {
        assertEquals(color, styled(color, null).color());
    }

    @ParameterizedTest
    @ValueSource(strings = {"#ff0000", "red", "ROSE", "rose;background:url(x)", "rgb(0,0,0)"})
    void colorsOutsideThePaletteAreRejected(String color) {
        assertEquals("INVALID_COLOR", assertThrows(RuleViolationException.class, () -> styled(color, null)).code());
    }

    @ParameterizedTest
    @ValueSource(strings = {"🙏", "⛪", "❤️", "🛠️", "👨‍👩‍👧", "🇪🇸", "👍🏽", "1️⃣", "🏳️‍🌈"})
    void singleEmojisIncludingComposedOnesAreAccepted(String emoji) {
        assertEquals(emoji, styled(null, emoji).emoji());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "1", "#", "é", "ab", "🙏🙏", "🙏 ", "🙏\n", "<b>", "hola", "🙏a"})
    void textThatIsNotASingleEmojiIsRejected(String emoji) {
        assertEquals("INVALID_EMOJI", assertThrows(RuleViolationException.class, () -> styled(null, emoji)).code());
    }

    @Test
    void anOverlongSequenceIsRejected() {
        String tooLong = "👨‍👩‍👧‍👦".repeat(4);
        assertThrows(RuleViolationException.class, () -> styled(null, tooLong));
    }

    @Test
    void cancelFinishAndExtendKeepTheStyle() {
        var booking = styled("sky", "🎵");
        assertEquals("sky", booking.cancel(at("11:00")).color());
        assertEquals("🎵", booking.cancel(at("11:00")).emoji());
        var running = styled("sky", "🎵");
        assertEquals("🎵", running.finish(at("12:20")).emoji());
        assertEquals("sky", running.extend(at("14:00"), at("12:20")).color());
    }

    @Test
    void rescheduleWithoutStyleKeepsItAndWithStyleReplacesOrRemovesIt() {
        var booking = styled("sky", "🎵");
        var target = new TimeInterval(at("14:00"), at("15:00"));

        var kept = booking.reschedule(3L, target, "otro", at("11:00"));
        assertEquals("sky", kept.color());
        assertEquals("🎵", kept.emoji());

        var changed = booking.reschedule(3L, target, "otro", "rose", "🙏", at("11:00"));
        assertEquals("rose", changed.color());
        assertEquals("🙏", changed.emoji());

        var removed = booking.reschedule(3L, target, "otro", null, null, at("11:00"));
        assertNull(removed.color());
        assertNull(removed.emoji());
    }

    @Test
    void anInvalidStyleOnRescheduleIsRejected() {
        var target = new TimeInterval(at("14:00"), at("15:00"));
        assertThrows(RuleViolationException.class,
                () -> styled(null, null).reschedule(3L, target, null, "nope", null, at("11:00")));
    }
}
