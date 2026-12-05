package com.spabila.domain.notification.port.out;

import com.spabila.domain.notification.model.Notification;

/** Deja un aviso en la bandeja de salida. No envía nada: de eso se ocupa el despachador, con reintentos. */
public interface NotificationPort {

    void enqueue(Notification notification);
}
