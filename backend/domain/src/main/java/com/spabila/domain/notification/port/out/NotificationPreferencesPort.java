package com.spabila.domain.notification.port.out;

import com.spabila.domain.notification.model.NotificationPreferences;

/** Preferencias de correo de cada persona. Quien no ha guardado nada tiene {@link NotificationPreferences#DEFAULTS}. */
public interface NotificationPreferencesPort {

    NotificationPreferences find(long userId);

    void save(long userId, NotificationPreferences preferences);
}
