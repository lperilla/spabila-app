package com.spabila.mail.smtp;

import static org.junit.jupiter.api.Assertions.*;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class IcsWriterTest {

    private static final Instant STAMP = Instant.parse("2026-12-05T10:00:00Z");

    private static CalendarEvent event(String uid, int sequence, String summary, String description) {
        return new CalendarEvent(uid, sequence, Instant.parse("2026-12-10T09:00:00Z"),
                Instant.parse("2026-12-10T10:30:00Z"), summary, "Sala 1, Templo", description);
    }

    private static String write(CalendarInvite.Method method, CalendarEvent... events) {
        return IcsWriter.write(new CalendarInvite(method, List.of(events)), STAMP, "reservas@spabila.test", "Ana", "ana@a.es");
    }

    @Test
    void aRequestHasTheCalendarFramingAndUtcTimes() {
        String ics = write(CalendarInvite.Method.REQUEST, event("booking-1@spabila", 7, "Sala 1 · Templo", "Ensayo"));

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"));
        assertTrue(ics.contains("\r\nMETHOD:REQUEST\r\n"));
        assertTrue(ics.contains("\r\nUID:booking-1@spabila\r\n"));
        assertTrue(ics.contains("\r\nDTSTAMP:20261205T100000Z\r\n"));
        assertTrue(ics.contains("\r\nDTSTART:20261210T090000Z\r\n"));
        assertTrue(ics.contains("\r\nDTEND:20261210T103000Z\r\n"));
        assertTrue(ics.contains("\r\nSEQUENCE:7\r\n"));
        assertTrue(ics.contains("\r\nSTATUS:CONFIRMED\r\n"));
        assertTrue(ics.contains("\r\nDESCRIPTION:Ensayo\r\n"));
        assertTrue(ics.replace("\r\n ", "").contains("ATTENDEE;CN=\"Ana\";ROLE=REQ-PARTICIPANT;PARTSTAT=ACCEPTED;RSVP=FALSE:mailto:ana@a.es"));
        assertFalse(ics.replace("\r\n", "").contains("\n"), "todos los saltos son CRLF");
    }

    @Test
    void aCancellationKeepsTheUidAndMarksItCancelled() {
        String ics = write(CalendarInvite.Method.CANCEL, event("booking-1@spabila", 9, "Sala 1 · Templo", ""));

        assertTrue(ics.contains("\r\nMETHOD:CANCEL\r\n"));
        assertTrue(ics.contains("\r\nUID:booking-1@spabila\r\n"));
        assertTrue(ics.contains("\r\nSTATUS:CANCELLED\r\n"));
        assertTrue(ics.contains("\r\nSEQUENCE:9\r\n"));
        assertFalse(ics.contains("DESCRIPTION"), "sin motivo no hay descripción");
    }

    @Test
    void aSeriesIsOneCalendarWithOneEventEach() {
        String ics = write(CalendarInvite.Method.REQUEST,
                event("booking-1@spabila", 1, "a", ""), event("booking-2@spabila", 1, "a", ""),
                event("booking-3@spabila", 1, "a", ""));

        assertEquals(1, ics.split("BEGIN:VCALENDAR", -1).length - 1);
        assertEquals(3, ics.split("BEGIN:VEVENT", -1).length - 1);
        assertEquals(3, ics.split("END:VEVENT", -1).length - 1);
    }

    @Test
    void textIsEscapedSoItCannotInjectLines() {
        String ics = write(CalendarInvite.Method.REQUEST,
                event("booking-1@spabila", 1, "A, B; C\\D", "uno\nENDLINE:falso\r\nBEGIN:VEVENT"));

        assertTrue(ics.contains("SUMMARY:A\\, B\\; C\\\\D\r\n"));
        assertTrue(ics.contains("DESCRIPTION:uno\\nENDLINE:falso\\nBEGIN:VEVENT\r\n"));
        assertEquals(1, ics.split("BEGIN:VEVENT", -1).length - 1 - (ics.contains("\\nBEGIN:VEVENT") ? 1 : 0));
    }

    @Test
    void longLinesAreFoldedAt75OctetsWithoutSplittingCharacters() {
        String long_ = "ñ".repeat(120) + "áéíóú€😀".repeat(10);
        String ics = write(CalendarInvite.Method.REQUEST, event("booking-1@spabila", 1, long_, ""));

        for (String physical : ics.split("\r\n")) {
            assertTrue(physical.getBytes(StandardCharsets.UTF_8).length <= 75, "línea de más de 75 octetos: " + physical);
        }
        String unfolded = ics.replace("\r\n ", "");
        assertTrue(unfolded.contains("SUMMARY:" + long_), "al desplegar queda el texto íntegro, sin caracteres rotos");
    }

    @Test
    void theAttendeeNameCannotBreakTheParameter() {
        String ics = IcsWriter.write(new CalendarInvite(CalendarInvite.Method.REQUEST,
                List.of(event("booking-1@spabila", 1, "a", ""))), STAMP, "r@s.test", "Ana \"X\"\nATTENDEE:evil", "ana@a.es");
        assertTrue(ics.contains("CN=\"Ana 'X' ATTENDEE:evil\""));
        assertEquals(1, ics.split("\r\nATTENDEE", -1).length - 1);
    }
}
