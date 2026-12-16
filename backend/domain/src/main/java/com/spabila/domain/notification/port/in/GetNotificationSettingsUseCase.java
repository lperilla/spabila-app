package com.spabila.domain.notification.port.in;

import com.spabila.domain.notification.model.NotificationSettings;

public interface GetNotificationSettingsUseCase {

    NotificationSettings execute();
}
