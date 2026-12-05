package com.spabila.domain.notification.port.out;

import com.spabila.domain.notification.model.Notification;

public interface EmailSenderPort {

    /** @throws RuntimeException si el correo no se pudo entregar al servidor de correo (se reintentará) */
    void send(Notification notification);

    /** Si hay un servidor de correo configurado. Sin él no se envía nada. */
    boolean isConfigured();
}
