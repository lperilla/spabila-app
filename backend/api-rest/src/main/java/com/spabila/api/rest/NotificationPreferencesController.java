package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.domain.notification.command.UpdateNotificationPreferencesCommand;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.port.in.GetNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.in.UpdateNotificationPreferencesUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Preferencias de correo de la persona que ha iniciado sesión. */
@RestController
@RequestMapping("/api/profile/notifications")
class NotificationPreferencesController {

    record PreferencesRequest(@NotNull Boolean notifyOwnActions, @NotNull Boolean notifyBookings,
                              @NotNull Boolean attachInvite, @NotNull Boolean notifyAdminAlerts) {
    }

    record PreferencesResponse(boolean notifyOwnActions, boolean notifyBookings, boolean attachInvite,
                               boolean notifyAdminAlerts) {

        static PreferencesResponse from(NotificationPreferences p) {
            return new PreferencesResponse(p.notifyOwnActions(), p.notifyBookings(), p.attachInvite(),
                    p.notifyAdminAlerts());
        }
    }

    private final GetNotificationPreferencesUseCase getPreferences;
    private final UpdateNotificationPreferencesUseCase updatePreferences;

    NotificationPreferencesController(GetNotificationPreferencesUseCase getPreferences,
                                      UpdateNotificationPreferencesUseCase updatePreferences) {
        this.getPreferences = getPreferences;
        this.updatePreferences = updatePreferences;
    }

    @GetMapping
    PreferencesResponse get(@AuthenticationPrincipal AppPrincipal user) {
        return PreferencesResponse.from(getPreferences.execute(user.id()));
    }

    @PutMapping
    PreferencesResponse update(@AuthenticationPrincipal AppPrincipal user,
                               @Valid @RequestBody PreferencesRequest request) {
        var preferences = new NotificationPreferences(request.notifyOwnActions(), request.notifyBookings(),
                request.attachInvite(), request.notifyAdminAlerts());
        return PreferencesResponse.from(
                updatePreferences.execute(new UpdateNotificationPreferencesCommand(user.id(), preferences)));
    }
}
