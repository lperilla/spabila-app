package com.spabila.domain.notification.command;

import com.spabila.domain.notification.model.NotificationPreferences;

public record UpdateNotificationPreferencesCommand(long userId, NotificationPreferences preferences) {
}
