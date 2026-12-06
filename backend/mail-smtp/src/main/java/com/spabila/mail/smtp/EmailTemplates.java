package com.spabila.mail.smtp;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.Notification;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Redacta cada aviso en español, en texto y en HTML. Todo dato se escapa antes de entrar en el HTML. */
final class EmailTemplates {

    private static final Locale ES = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm", ES);
    private static final int MAX_LISTED = 12;
    private static final String BRAND = "#102D50";

    private final String publicUrl;

    EmailTemplates(String publicUrl) {
        this.publicUrl = publicUrl == null ? "" : publicUrl.trim();
    }

    RenderedEmail render(Notification n) {
        String name = n.recipientName().isBlank() ? "" : " " + n.recipientName();
        List<String> lines = new ArrayList<>();
        String subject;
        String intro;
        switch (n.type()) {
            case ACCOUNT_REQUESTED -> {
                subject = "Hemos recibido tu solicitud en spabila";
                intro = "Hola" + name + ", hemos recibido tu solicitud de acceso. Un administrador la revisará y te "
                        + "avisaremos por correo cuando tu cuenta esté aprobada.";
            }
            case ADMIN_NEW_REQUEST -> {
                subject = "Nueva solicitud de acceso a spabila";
                intro = n.data().getOrDefault("requesterName", "Una persona") + " ("
                        + n.data().getOrDefault("requesterEmail", "") + ") ha pedido acceso. Entra en Administración "
                        + "para aprobarla o rechazarla.";
            }
            case ACCOUNT_APPROVED -> {
                subject = "Tu cuenta de spabila está aprobada";
                intro = "Hola" + name + ", tu cuenta ya está aprobada: puedes entrar y reservar espacios.";
            }
            case ACCOUNT_REJECTED -> {
                subject = "Tu solicitud de acceso a spabila no ha sido aprobada";
                intro = "Hola" + name + ", tu solicitud de acceso no ha sido aprobada. Si crees que es un error, "
                        + "contacta con quien administra el servicio.";
            }
            case ACCOUNT_BLOCKED -> {
                subject = "Tu cuenta de spabila está bloqueada";
                intro = "Hola" + name + ", tu cuenta está bloqueada y no puedes entrar ni reservar. Si crees que es "
                        + "un error, contacta con quien administra el servicio.";
            }
            case ACCOUNT_REACTIVATED -> {
                subject = "Tu cuenta de spabila vuelve a estar activa";
                intro = "Hola" + name + ", tu cuenta vuelve a estar activa: ya puedes entrar y reservar.";
            }
            case PASSWORD_CHANGED -> {
                subject = "Has cambiado tu contraseña de spabila";
                intro = "Hola" + name + ", la contraseña de tu cuenta se ha cambiado hace un momento. Si no has sido "
                        + "tú, avisa cuanto antes a quien administra el servicio.";
            }
            case PASSWORD_RESET_BY_ADMIN -> {
                subject = "Un administrador ha restablecido tu contraseña de spabila";
                intro = "Hola" + name + ", un administrador ha restablecido la contraseña de tu cuenta con una "
                        + "contraseña temporal, que te entregará por otro medio. Al entrar tendrás que elegir una "
                        + "contraseña nueva. Si no esperabas este cambio, avisa cuanto antes a quien administra el servicio.";
            }
            case ACCOUNT_DELETED -> {
                subject = "Tu cuenta de spabila ha sido eliminada";
                intro = "Hola" + name + ", un administrador ha eliminado tu cuenta de spabila y todas tus reservas. "
                        + "Ya no podrás entrar. Si crees que es un error, contacta con quien administra el servicio.";
            }
            case PROFILE_UPDATED -> {
                subject = "Se han actualizado tus datos en spabila";
                intro = "Hola" + name + ", se han actualizado los datos de tu perfil. Si no has sido tú, avisa "
                        + "cuanto antes a quien administra el servicio.";
            }
            case BOOKING_CREATED, BOOKING_SERIES_CREATED -> {
                List<CalendarEvent> events = n.invite().events();
                subject = events.size() > 1
                        ? "Serie de " + events.size() + " reservas confirmada: " + events.get(0).summary()
                        : "Reserva confirmada: " + events.get(0).summary();
                intro = "Hola" + name + (events.size() > 1 ? ", tus reservas están confirmadas." : ", tu reserva está confirmada.")
                        + " Añade " + (events.size() > 1 ? "el fichero adjunto" : "el fichero adjunto")
                        + " a tu calendario (Gmail, Outlook, Apple…) con el botón del correo o abriéndolo.";
                lines.addAll(describe(n));
            }
            case BOOKING_UPDATED -> {
                List<CalendarEvent> events = n.invite().events();
                subject = "Reserva modificada: " + events.get(0).summary();
                intro = "Hola" + name + ", " + byWhom(n, "se ha modificado") + ". Tu calendario se actualizará al "
                        + "abrir el fichero adjunto.";
                lines.addAll(describe(n));
            }
            case BOOKING_CANCELLED -> {
                List<CalendarEvent> events = n.invite().events();
                subject = events.size() > 1 ? "Reservas canceladas (" + events.size() + "): " + events.get(0).summary()
                        : "Reserva cancelada: " + events.get(0).summary();
                intro = "Hola" + name + ", " + byWhom(n, events.size() > 1 ? "se han cancelado estas reservas"
                        : "se ha cancelado esta reserva") + ". Se quitará de tu calendario al abrir el fichero adjunto.";
                lines.addAll(describe(n));
            }
            default -> throw new IllegalArgumentException("Tipo de aviso sin plantilla: " + n.type());
        }
        subject = subject.replaceAll("[\\r\\n]+", " ");
        return new RenderedEmail(subject, text(intro, lines), html(subject, intro, lines));
    }

    private static String byWhom(Notification n, String what) {
        String actor = n.data().get("actorName");
        return actor == null ? what : actor + " (administración) ha hecho que " + what.replaceFirst("^se ha ", "se haya ");
    }

    private static List<String> describe(Notification n) {
        ZoneId zone = ZoneId.of(n.data().getOrDefault("timezone", "UTC"));
        List<CalendarEvent> events = n.invite().events();
        List<String> lines = new ArrayList<>();
        for (CalendarEvent e : events.stream().limit(MAX_LISTED).toList()) {
            lines.add(capitalize(DAY.format(e.start().atZone(zone))) + ", " + hour(e.start(), zone) + " a "
                    + hour(e.end(), zone) + " · " + e.summary());
        }
        if (events.size() > MAX_LISTED) {
            lines.add("… y " + (events.size() - MAX_LISTED) + " más.");
        }
        String reason = events.get(0).description();
        if (reason != null && !reason.isBlank() && n.invite().method() == com.spabila.domain.notification.model.CalendarInvite.Method.REQUEST) {
            lines.add("Motivo: " + reason);
        }
        return lines;
    }

    private static String hour(Instant instant, ZoneId zone) {
        return HOUR.format(instant.atZone(zone));
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private String text(String intro, List<String> lines) {
        var sb = new StringBuilder(intro).append("\n\n");
        lines.forEach(l -> sb.append("- ").append(l).append('\n'));
        if (!lines.isEmpty()) {
            sb.append('\n');
        }
        if (!publicUrl.isEmpty()) {
            sb.append("Abrir spabila: ").append(publicUrl).append("\n\n");
        }
        return sb.append("Este correo es automático: lo recibes por tener una cuenta en spabila.").toString();
    }

    private String html(String title, String intro, List<String> lines) {
        var sb = new StringBuilder();
        sb.append("<!doctype html><html lang=\"es\"><body style=\"margin:0;background:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#1e293b\">");
        sb.append("<div style=\"max-width:560px;margin:0 auto;padding:16px\">");
        sb.append("<div style=\"background:").append(BRAND).append(";color:#ffffff;padding:16px 20px;border-radius:12px 12px 0 0;font-size:20px;font-weight:bold\">spabila</div>");
        sb.append("<div style=\"background:#ffffff;padding:20px;border-radius:0 0 12px 12px;line-height:1.5\">");
        sb.append("<h1 style=\"font-size:18px;margin:0 0 12px;color:").append(BRAND).append("\">").append(escape(title)).append("</h1>");
        sb.append("<p style=\"margin:0 0 12px\">").append(escape(intro)).append("</p>");
        if (!lines.isEmpty()) {
            sb.append("<ul style=\"margin:0 0 12px;padding-left:20px\">");
            lines.forEach(l -> sb.append("<li>").append(escape(l)).append("</li>"));
            sb.append("</ul>");
        }
        if (!publicUrl.isEmpty()) {
            sb.append("<p style=\"margin:0 0 12px\"><a href=\"").append(escape(publicUrl))
                    .append("\" style=\"color:").append(BRAND).append("\">Abrir spabila</a></p>");
        }
        sb.append("<p style=\"margin:16px 0 0;font-size:12px;color:#64748b\">Este correo es automático: lo recibes por tener una cuenta en spabila.</p>");
        sb.append("</div></div></body></html>");
        return sb.toString();
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
