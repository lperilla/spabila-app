package com.spabila.domain.notification.port.in;

import com.spabila.domain.notification.model.NotificationSettings;

public interface UpdateNotificationSettingsUseCase {

    NotificationSettings execute(NotificationSettings settings);
}
