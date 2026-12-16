package com.spabila.domain.notification.model;

import java.util.Map;

/**
 * Un aviso por correo: a quién, de qué tipo, con qué datos y, en las reservas, la invitación de calendario.
 * {@code data} solo lleva texto sencillo; nunca contraseñas.
 */
public record Notification(NotificationType type, String recipientEmail, String recipientName,
                           Map<String, String> data, CalendarInvite invite) {

    public Notification {
        if (type == null || recipientEmail == null || recipientEmail.isBlank()) {
            throw new IllegalArgumentException("El aviso necesita un tipo y un destinatario");
        }
        recipientName = recipientName == null ? "" : recipientName;
        data = data == null ? Map.of() : Map.copyOf(data);
    }

    public boolean hasInvite() {
        return invite != null;
    }

    public Notification withoutInvite() {
        return invite == null ? this : new Notification(type, recipientEmail, recipientName, data, null);
    }
}
