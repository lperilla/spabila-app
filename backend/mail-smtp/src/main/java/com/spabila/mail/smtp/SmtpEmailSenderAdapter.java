package com.spabila.mail.smtp;

import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.port.out.EmailSenderPort;
import jakarta.activation.DataHandler;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

/** Adaptador de salida: envía los avisos por SMTP. Si hay invitación, el .ics va dentro y como adjunto. */
public class SmtpEmailSenderAdapter implements EmailSenderPort {

    private final JavaMailSender mailSender;
    private final String from;
    private final EmailTemplates templates;
    private final Clock clock;
    private final boolean configured;

    /**
     * @param mailSender  null si no hay servidor de correo configurado
     * @param publicUrl   dirección pública de la aplicación (opcional), para el enlace de los correos
     */
    public SmtpEmailSenderAdapter(JavaMailSender mailSender, String from, String publicUrl, Clock clock) {
        this.mailSender = mailSender;
        this.from = from;
        this.templates = new EmailTemplates(publicUrl);
        this.clock = clock;
        this.configured = mailSender != null && from != null && !from.isBlank();
    }

    @Override
    public boolean isConfigured() {
        return configured;
    }

    @Override
    public void send(Notification notification) {
        if (!configured) {
            throw new IllegalStateException("No hay servidor de correo configurado");
        }
        try {
            mailSender.send(build(notification));
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new IllegalStateException("No se pudo preparar el correo", e);
        }
    }

    /** Monta el mensaje sin enviarlo (así se prueba su estructura sin servidor). */
    MimeMessage build(Notification n) throws MessagingException, UnsupportedEncodingException {
        RenderedEmail email = templates.render(n);
        MimeMessage message = mailSender.createMimeMessage();
        message.setFrom(new InternetAddress(from, "spabila", StandardCharsets.UTF_8.name()));
        message.setRecipient(MimeMessage.RecipientType.TO,
                new InternetAddress(n.recipientEmail(), n.recipientName(), StandardCharsets.UTF_8.name()));
        message.setSubject(email.subject(), StandardCharsets.UTF_8.name());
        message.setSentDate(java.util.Date.from(clock.instant()));

        MimeMultipart alternative = new MimeMultipart("alternative");
        alternative.addBodyPart(part(email.text(), "text/plain; charset=UTF-8"));
        alternative.addBodyPart(part(email.html(), "text/html; charset=UTF-8"));

        if (!n.hasInvite()) {
            message.setContent(alternative);
            return message;
        }

        String ics = IcsWriter.write(n.invite(), clock.instant(), from, n.recipientName(), n.recipientEmail());
        String method = n.invite().method() == CalendarInvite.Method.CANCEL ? "CANCEL" : "REQUEST";
        // La parte text/calendar dentro de la alternativa es la que Gmail y Outlook muestran como invitación.
        alternative.addBodyPart(part(ics, "text/calendar; charset=UTF-8; method=" + method));

        MimeBodyPart body = new MimeBodyPart();
        body.setContent(alternative);
        MimeBodyPart attachment = new MimeBodyPart();
        attachment.setDataHandler(new DataHandler(
                new ByteArrayDataSource(ics.getBytes(StandardCharsets.UTF_8), "text/calendar; method=" + method)));
        attachment.setFileName("reserva.ics");
        attachment.setDisposition("attachment");

        MimeMultipart mixed = new MimeMultipart("mixed");
        mixed.addBodyPart(body);
        mixed.addBodyPart(attachment);
        message.setContent(mixed);
        return message;
    }

    private static MimeBodyPart part(String content, String contentType) throws MessagingException {
        MimeBodyPart part = new MimeBodyPart();
        part.setContent(content, contentType);
        return part;
    }
}
