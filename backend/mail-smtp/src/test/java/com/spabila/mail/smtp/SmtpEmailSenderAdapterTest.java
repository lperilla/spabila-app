package com.spabila.mail.smtp;

import static org.junit.jupiter.api.Assertions.*;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class SmtpEmailSenderAdapterTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC);
    private final SmtpEmailSenderAdapter adapter =
            new SmtpEmailSenderAdapter(new JavaMailSenderImpl(), "reservas@spabila.test", "https://spabila.example", CLOCK);

    private static Notification invite(CalendarInvite.Method method) {
        var event = new CalendarEvent("booking-1@spabila", 3, Instant.parse("2026-12-10T09:00:00Z"),
                Instant.parse("2026-12-10T10:00:00Z"), "Sala 1 · Templo", "Sala 1, Templo", "Ensayo");
        return new Notification(NotificationType.BOOKING_CREATED, "ana@a.es", "Ana María",
                Map.of("timezone", "Europe/Madrid"), new CalendarInvite(method, List.of(event)));
    }

    private static String raw(MimeMessage message) throws Exception {
        var out = new ByteArrayOutputStream();
        message.writeTo(out);
        return out.toString("UTF-8");
    }

    @Test
    void aNoticeWithoutInviteIsTextAndHtml() throws Exception {
        var n = new Notification(NotificationType.PASSWORD_CHANGED, "ana@a.es", "Ana", Map.of(), null);
        MimeMessage message = adapter.build(n);
        message.saveChanges();

        assertTrue(message.getContentType().startsWith("multipart/alternative"), message.getContentType());
        assertEquals(2, ((MimeMultipart) message.getContent()).getCount());
        assertEquals("Has cambiado tu contraseña de spabila", message.getSubject());
        assertEquals("ana@a.es", ((jakarta.mail.internet.InternetAddress) message.getAllRecipients()[0]).getAddress());
    }

    @Test
    void aBookingCarriesTheInviteInsideAndAsAnAttachment() throws Exception {
        MimeMessage message = adapter.build(invite(CalendarInvite.Method.REQUEST));
        message.saveChanges();
        String raw = raw(message);

        assertTrue(message.getContentType().startsWith("multipart/mixed"), message.getContentType());
        assertTrue(raw.contains("multipart/alternative"));
        assertTrue(raw.contains("text/calendar; charset=UTF-8; method=REQUEST"), raw);
        assertTrue(raw.contains("filename=reserva.ics"), raw);
        assertEquals(2, raw.split("BEGIN:VCALENDAR", -1).length - 1, "el .ics va dentro y como adjunto");
    }

    @Test
    void aCancellationUsesMethodCancel() throws Exception {
        MimeMessage message = adapter.build(invite(CalendarInvite.Method.CANCEL));
        message.saveChanges();
        String raw = raw(message);

        assertTrue(raw.contains("method=CANCEL"));
        assertTrue(raw.contains("METHOD:CANCEL"));
        assertFalse(raw.contains("METHOD:REQUEST"));
    }

    @Test
    void withoutAServerItIsNotConfiguredAndRefusesToSend() {
        var off = new SmtpEmailSenderAdapter(null, "reservas@spabila.test", "", CLOCK);
        assertFalse(off.isConfigured());
        assertThrows(IllegalStateException.class, () -> off.send(invite(CalendarInvite.Method.REQUEST)));
        assertTrue(adapter.isConfigured());
    }
}
