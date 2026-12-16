package com.spabila.domain.notification.port.out;

import com.spabila.domain.notification.model.NotificationSettings;

/** Ajustes globales del envío de correos. Sin nada guardado valen {@link NotificationSettings#DEFAULTS}. */
public interface NotificationSettingsPort {

    NotificationSettings find();

    void save(NotificationSettings settings);
}
