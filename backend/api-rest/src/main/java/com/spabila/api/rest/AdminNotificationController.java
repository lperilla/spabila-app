package com.spabila.api.rest;

import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationUsage;
import com.spabila.domain.notification.port.in.GetNotificationSettingsUseCase;
import com.spabila.domain.notification.port.in.GetNotificationUsageUseCase;
import com.spabila.domain.notification.port.in.UpdateNotificationSettingsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

/** Ajustes globales del envío de correos. Solo el superadministrador (lo impone SecurityConfig). */
@RestController
@RequestMapping("/api/admin/notifications")
class AdminNotificationController {

    record SettingsRequest(@NotNull Boolean emailsEnabled, @NotNull Boolean bookingsEnabled,
                           @NotNull Boolean adminAlertsEnabled) {
    }

    record SettingsResponse(boolean emailsEnabled, boolean bookingsEnabled, boolean adminAlertsEnabled) {

        static SettingsResponse from(NotificationSettings s) {
            return new SettingsResponse(s.emailsEnabled(), s.bookingsEnabled(), s.adminAlertsEnabled());
        }
    }

    record UsageResponse(long sentLast24Hours, long sentLast14Days) {

        static UsageResponse from(NotificationUsage u) {
            return new UsageResponse(u.sentLast24Hours(), u.sentLast14Days());
        }
    }

    private final GetNotificationSettingsUseCase getSettings;
    private final UpdateNotificationSettingsUseCase updateSettings;
    private final GetNotificationUsageUseCase getUsage;

    AdminNotificationController(GetNotificationSettingsUseCase getSettings,
                                UpdateNotificationSettingsUseCase updateSettings,
                                GetNotificationUsageUseCase getUsage) {
        this.getSettings = getSettings;
        this.updateSettings = updateSettings;
        this.getUsage = getUsage;
    }

    @GetMapping("/settings")
    SettingsResponse settings() {
        return SettingsResponse.from(getSettings.execute());
    }

    @PutMapping("/settings")
    SettingsResponse update(@Valid @RequestBody SettingsRequest request) {
        return SettingsResponse.from(updateSettings.execute(new NotificationSettings(
                request.emailsEnabled(), request.bookingsEnabled(), request.adminAlertsEnabled())));
    }

    @GetMapping("/usage")
    UsageResponse usage() {
        return UsageResponse.from(getUsage.execute());
    }
}
