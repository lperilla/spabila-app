package com.spabila.application.notification.usecase;

import com.spabila.domain.notification.command.UpdateNotificationPreferencesCommand;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.port.in.UpdateNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;

public class UpdateNotificationPreferencesService implements UpdateNotificationPreferencesUseCase {

    private final NotificationPreferencesPort preferences;

    public UpdateNotificationPreferencesService(NotificationPreferencesPort preferences) {
        this.preferences = preferences;
    }

    @Override
    public NotificationPreferences execute(UpdateNotificationPreferencesCommand command) {
        preferences.save(command.userId(), command.preferences());
        return command.preferences();
    }
}
