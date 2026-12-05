package com.spabila.mail.smtp;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Escribe un iCalendar (RFC 5545) con uno o varios eventos. Horas en UTC, saltos CRLF, líneas plegadas a 75 octetos
 * y texto escapado. Sin librerías: el formato que necesitamos es corto.
 */
final class IcsWriter {

    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC);
    private static final String CRLF = "\r\n";
    private static final int MAX_OCTETS = 75;

    private IcsWriter() {
    }

    static String write(CalendarInvite invite, Instant stamp, String organizerEmail, String attendeeName,
                        String attendeeEmail) {
        boolean cancel = invite.method() == CalendarInvite.Method.CANCEL;
        var out = new StringBuilder();
        line(out, "BEGIN:VCALENDAR");
        line(out, "PRODID:-//spabila//Reservas//ES");
        line(out, "VERSION:2.0");
        line(out, "CALSCALE:GREGORIAN");
        line(out, "METHOD:" + invite.method());
        for (CalendarEvent e : invite.events()) {
            line(out, "BEGIN:VEVENT");
            line(out, "UID:" + e.uid());
            line(out, "DTSTAMP:" + UTC.format(stamp));
            line(out, "DTSTART:" + UTC.format(e.start()));
            line(out, "DTEND:" + UTC.format(e.end()));
            line(out, "SEQUENCE:" + e.sequence());
            line(out, "SUMMARY:" + escape(e.summary()));
            if (e.location() != null && !e.location().isBlank()) {
                line(out, "LOCATION:" + escape(e.location()));
            }
            if (e.description() != null && !e.description().isBlank()) {
                line(out, "DESCRIPTION:" + escape(e.description()));
            }
            line(out, "STATUS:" + (cancel ? "CANCELLED" : "CONFIRMED"));
            line(out, "TRANSP:" + (cancel ? "TRANSPARENT" : "OPAQUE"));
            line(out, "ORGANIZER;CN=spabila:mailto:" + organizerEmail);
            line(out, "ATTENDEE;CN=" + param(attendeeName) + ";ROLE=REQ-PARTICIPANT;PARTSTAT=ACCEPTED;RSVP=FALSE:mailto:"
                    + attendeeEmail);
            line(out, "END:VEVENT");
        }
        line(out, "END:VCALENDAR");
        return out.toString();
    }

    /** Texto de un valor: se escapan la barra, el punto y coma, la coma y los saltos de línea. */
    static String escape(String text) {
        return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "\\n");
    }

    /** Valor de un parámetro (CN): entre comillas, y sin comillas ni saltos que lo rompan. */
    private static String param(String value) {
        String clean = value == null ? "" : value.replace("\"", "'").replace("\r", " ").replace("\n", " ");
        return "\"" + clean + "\"";
    }

    /** Añade una línea plegada: máximo 75 octetos, sin partir un carácter UTF-8, y las siguientes empiezan con un espacio. */
    private static void line(StringBuilder out, String content) {
        int octets = 0;
        int limit = MAX_OCTETS;
        for (int i = 0; i < content.length(); ) {
            int cp = content.codePointAt(i);
            int size = new String(Character.toChars(cp)).getBytes(StandardCharsets.UTF_8).length;
            if (octets + size > limit) {
                out.append(CRLF).append(' ');
                octets = 0;
                limit = MAX_OCTETS - 1; // el espacio inicial cuenta
            }
            out.appendCodePoint(cp);
            octets += size;
            i += Character.charCount(cp);
        }
        out.append(CRLF);
    }
}
