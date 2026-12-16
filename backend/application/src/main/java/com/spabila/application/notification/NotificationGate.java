package com.spabila.application.notification;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;
import com.spabila.domain.notification.service.NotificationPolicy;
import com.spabila.domain.user.model.User;

/**
 * Puerta única de los avisos: aplica los ajustes globales y las preferencias del destinatario antes de dejar el aviso
 * en la bandeja. Lo que no se envía ni se guarda. Se llama dentro de la unidad de trabajo de la operación.
 */
public class NotificationGate {

    private final NotificationPort notifications;
    private final NotificationSettingsPort settings;
    private final NotificationPreferencesPort preferences;
    private final NotificationPolicy policy;

    public NotificationGate(NotificationPort notifications, NotificationSettingsPort settings,
                            NotificationPreferencesPort preferences, NotificationPolicy policy) {
        this.notifications = notifications;
        this.settings = settings;
        this.preferences = preferences;
        this.policy = policy;
    }

    /** @param byRecipient el hecho lo provocó el propio destinatario */
    public void enqueue(User recipient, boolean byRecipient, Notification notification) {
        // Una persona aún sin id no ha podido guardar preferencias: valen las de por defecto.
        var recipientPreferences = recipient.id() == null
                ? NotificationPreferences.DEFAULTS : preferences.find(recipient.id());
        policy.decide(notification, settings.find(), recipientPreferences, byRecipient)
                .ifPresent(notifications::enqueue);
    }
}
