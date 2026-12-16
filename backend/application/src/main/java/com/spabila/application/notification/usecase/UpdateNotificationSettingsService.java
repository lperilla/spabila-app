package com.spabila.application.notification.usecase;

import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.port.in.UpdateNotificationSettingsUseCase;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;

public class UpdateNotificationSettingsService implements UpdateNotificationSettingsUseCase {

    private final NotificationSettingsPort settings;

    public UpdateNotificationSettingsService(NotificationSettingsPort settings) {
        this.settings = settings;
    }

    @Override
    public NotificationSettings execute(NotificationSettings newSettings) {
        settings.save(newSettings);
        return newSettings;
    }
}
