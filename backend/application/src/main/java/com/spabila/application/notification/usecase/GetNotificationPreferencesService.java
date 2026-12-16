package com.spabila.application.notification.usecase;

import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.port.in.GetNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;

public class GetNotificationPreferencesService implements GetNotificationPreferencesUseCase {

    private final NotificationPreferencesPort preferences;

    public GetNotificationPreferencesService(NotificationPreferencesPort preferences) {
        this.preferences = preferences;
    }

    @Override
    public NotificationPreferences execute(long userId) {
        return preferences.find(userId);
    }
}
