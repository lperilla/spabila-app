package com.spabila.application.notification.usecase;

import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.port.in.GetNotificationSettingsUseCase;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;

public class GetNotificationSettingsService implements GetNotificationSettingsUseCase {

    private final NotificationSettingsPort settings;

    public GetNotificationSettingsService(NotificationSettingsPort settings) {
        this.settings = settings;
    }

    @Override
    public NotificationSettings execute() {
        return settings.find();
    }
}
