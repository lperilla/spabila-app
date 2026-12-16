package com.spabila.domain.notification.port.in;

import com.spabila.domain.notification.command.UpdateNotificationPreferencesCommand;
import com.spabila.domain.notification.model.NotificationPreferences;

public interface UpdateNotificationPreferencesUseCase {

    NotificationPreferences execute(UpdateNotificationPreferencesCommand command);
}
