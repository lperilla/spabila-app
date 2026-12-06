package com.spabila.mail.smtp;

import static org.junit.jupiter.api.Assertions.*;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EmailTemplatesTest {

    private final EmailTemplates templates = new EmailTemplates("https://spabila.example");

    private static Notification booking(NotificationType type, CalendarInvite.Method method, int count, Map<String, String> data) {
        var events = new java.util.ArrayList<CalendarEvent>();
        for (int i = 0; i < count; i++) {
            Instant start = Instant.parse("2026-12-10T09:00:00Z").plusSeconds(7L * 86400 * i);
            events.add(new CalendarEvent("booking-" + i + "@spabila", 1, start, start.plusSeconds(3600),
                    "Sala 1 · Templo", "Sala 1, Templo", method == CalendarInvite.Method.REQUEST ? "Ensayo <b>" : ""));
        }
        var all = new java.util.HashMap<>(data);
        all.putIfAbsent("timezone", "Europe/Madrid");
        return new Notification(type, "ana@a.es", "Ana", all, new CalendarInvite(method, events));
    }

    @Test
    void everyTypeHasATemplate() {
        for (NotificationType type : NotificationType.values()) {
            Notification n = type.name().startsWith("BOOKING")
                    ? booking(type, type == NotificationType.BOOKING_CANCELLED ? CalendarInvite.Method.CANCEL
                            : CalendarInvite.Method.REQUEST, 1, Map.of())
                    : new Notification(type, "ana@a.es", "Ana", Map.of("requesterName", "Pep", "requesterEmail", "p@a.es"), null);
            RenderedEmail email = templates.render(n);
            assertFalse(email.subject().isBlank(), type.toString());
            assertFalse(email.text().isBlank(), type.toString());
            assertTrue(email.html().contains("</html>"), type.toString());
        }
    }

    @Test
    void aBookingShowsTheLocalTimeOfThePlaceInSpanish() {
        var email = templates.render(booking(NotificationType.BOOKING_CREATED, CalendarInvite.Method.REQUEST, 1, Map.of()));

        assertEquals("Reserva confirmada: Sala 1 · Templo", email.subject());
        assertTrue(email.text().contains("Jueves 10 de diciembre de 2026, 10:00 a 11:00 · Sala 1 · Templo"), email.text());
        assertTrue(email.text().contains("Motivo: Ensayo <b>"));
    }

    @Test
    void aSeriesIsListedAndTruncated() {
        var email = templates.render(booking(NotificationType.BOOKING_SERIES_CREATED, CalendarInvite.Method.REQUEST, 20, Map.of()));

        assertTrue(email.subject().startsWith("Serie de 20 reservas confirmada"));
        assertTrue(email.text().contains("… y 8 más."));
    }

    @Test
    void cancellationsDoNotRepeatTheReasonAndNameTheAdmin() {
        var email = templates.render(booking(NotificationType.BOOKING_CANCELLED, CalendarInvite.Method.CANCEL, 3,
                Map.of("actorName", "Admin")));

        assertEquals("Reservas canceladas (3): Sala 1 · Templo", email.subject());
        assertTrue(email.text().contains("Admin (administración)"), email.text());
        assertFalse(email.text().contains("Motivo"));
    }

    @Test
    void htmlEscapesEveryDatum() {
        var email = templates.render(new Notification(NotificationType.ADMIN_NEW_REQUEST, "ad@a.es", "Admin",
                Map.of("requesterName", "<script>alert(1)</script>", "requesterEmail", "x@y.z"), null));
        assertFalse(email.html().contains("<script>"));
        assertTrue(email.html().contains("&lt;script&gt;"));

        var booking = templates.render(booking(NotificationType.BOOKING_CREATED, CalendarInvite.Method.REQUEST, 1, Map.of()));
        assertFalse(booking.html().contains("Ensayo <b>"));
        assertTrue(booking.html().contains("Ensayo &lt;b&gt;"));
    }

    @Test
    void theSubjectCannotCarryLineBreaks() {
        var n = new Notification(NotificationType.BOOKING_CREATED, "ana@a.es", "Ana", Map.of("timezone", "UTC"),
                new CalendarInvite(CalendarInvite.Method.REQUEST, List.of(new CalendarEvent("booking-1@spabila", 1,
                        Instant.parse("2026-12-10T09:00:00Z"), Instant.parse("2026-12-10T10:00:00Z"),
                        "Sala\r\nBcc: x@y.z", "", ""))));
        assertFalse(templates.render(n).subject().contains("\n"));
    }

    @Test
    void theAdminResetAndDeletionNoticesAreRendered() {
        var reset = templates.render(new Notification(NotificationType.PASSWORD_RESET_BY_ADMIN, "ana@a.es", "Ana", Map.of(), null));
        var deleted = templates.render(new Notification(NotificationType.ACCOUNT_DELETED, "ana@a.es", "Ana", Map.of(), null));

        assertTrue(reset.subject().contains("restablecido"));
        assertTrue(reset.text().contains("contraseña temporal"));
        assertTrue(deleted.subject().contains("eliminada"));
        assertTrue(deleted.text().contains("todas tus reservas"));
    }

    @Test
    void thePasswordNoticeNeverMentionsAPassword() {
        var email = templates.render(new Notification(NotificationType.PASSWORD_CHANGED, "ana@a.es", "Ana", Map.of(), null));
        assertTrue(email.text().contains("Si no has sido tú"));
        assertTrue(email.text().contains("https://spabila.example"));
    }
}
