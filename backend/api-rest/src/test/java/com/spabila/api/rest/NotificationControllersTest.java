package com.spabila.api.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.notification.command.UpdateNotificationPreferencesCommand;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationUsage;
import com.spabila.domain.notification.port.in.GetNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.in.GetNotificationSettingsUseCase;
import com.spabila.domain.notification.port.in.GetNotificationUsageUseCase;
import com.spabila.domain.notification.port.in.UpdateNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.in.UpdateNotificationSettingsUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest({NotificationPreferencesController.class, AdminNotificationController.class})
@SecurityImport
class NotificationControllersTest extends ApiTestSupport {

    @MockitoBean GetNotificationPreferencesUseCase getPreferences;
    @MockitoBean UpdateNotificationPreferencesUseCase updatePreferences;
    @MockitoBean GetNotificationSettingsUseCase getSettings;
    @MockitoBean UpdateNotificationSettingsUseCase updateSettings;
    @MockitoBean GetNotificationUsageUseCase getUsage;

    private static final String BODY = """
            {"notifyOwnActions":true,"notifyBookings":false,"attachInvite":true,"notifyAdminAlerts":false}""";

    @Test
    void laPersonaLeeSusPreferenciasConSuId() throws Exception {
        when(getPreferences.execute(7L)).thenReturn(NotificationPreferences.DEFAULTS);

        mvc.perform(get("/api/profile/notifications").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifyOwnActions").value(false))
                .andExpect(jsonPath("$.notifyBookings").value(true))
                .andExpect(jsonPath("$.attachInvite").value(true));
    }

    @Test
    void laPersonaGuardaSusPreferencias() throws Exception {
        when(updatePreferences.execute(any())).thenAnswer(i -> ((UpdateNotificationPreferencesCommand) i.getArgument(0)).preferences());

        mvc.perform(put("/api/profile/notifications").with(user()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifyOwnActions").value(true));

        var captor = ArgumentCaptor.forClass(UpdateNotificationPreferencesCommand.class);
        verify(updatePreferences).execute(captor.capture());
        assertEquals(7L, captor.getValue().userId());
        assertFalse(captor.getValue().preferences().notifyBookings());
    }

    @Test
    void unaPeticionIncompletaSeRechaza() throws Exception {
        mvc.perform(put("/api/profile/notifications").with(user()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notifyOwnActions\":true}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(updatePreferences);
    }

    @Test
    void sinSesionNoSePuedenLeerLasPreferencias() throws Exception {
        mvc.perform(get("/api/profile/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void elSuperadministradorLeeYCambiaLosAjustesYVeElUso() throws Exception {
        when(getSettings.execute()).thenReturn(NotificationSettings.DEFAULTS);
        when(updateSettings.execute(any())).thenAnswer(i -> i.getArgument(0));
        when(getUsage.execute()).thenReturn(new NotificationUsage(3, 40));

        mvc.perform(get("/api/admin/notifications/settings").with(superAdmin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emailsEnabled").value(true));
        mvc.perform(put("/api/admin/notifications/settings").with(superAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emailsEnabled\":false,\"bookingsEnabled\":true,\"adminAlertsEnabled\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emailsEnabled").value(false));
        mvc.perform(get("/api/admin/notifications/usage").with(superAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sentLast24Hours").value(3))
                .andExpect(jsonPath("$.sentLast14Days").value(40));
    }

    @Test
    void unGestorNoPuedeTocarLosAjustesGlobales() throws Exception {
        mvc.perform(get("/api/admin/notifications/settings").with(admin())).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/notifications/settings").with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emailsEnabled\":false,\"bookingsEnabled\":true,\"adminAlertsEnabled\":true}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(updateSettings);
    }
}
