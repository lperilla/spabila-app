package com.spabila.domain.notification.service;

import static org.junit.jupiter.api.Assertions.*;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotificationPolicyTest {

    private final NotificationPolicy policy = new NotificationPolicy();
    private static final NotificationSettings ON = NotificationSettings.DEFAULTS;
    private static final NotificationPreferences DEFAULTS = NotificationPreferences.DEFAULTS;

    private static Notification of(NotificationType type) {
        return new Notification(type, "a@a.es", "Ana", Map.of(), null);
    }

    private static Notification bookingWithInvite() {
        var event = new CalendarEvent("booking-1@spabila", 0, Instant.parse("2030-01-01T10:00:00Z"),
                Instant.parse("2030-01-01T11:00:00Z"), "Sala", "Templo", "Coro");
        return new Notification(NotificationType.BOOKING_CREATED, "a@a.es", "Ana", Map.of(),
                new CalendarInvite(CalendarInvite.Method.REQUEST, List.of(event)));
    }

    @Test
    void porDefectoNoSeAvisaDeLoQueUnoHaceASiMismo() {
        assertTrue(policy.decide(of(NotificationType.BOOKING_CREATED), ON, DEFAULTS, true).isEmpty());
        assertTrue(policy.decide(of(NotificationType.BOOKING_UPDATED), ON, DEFAULTS, true).isEmpty());
        assertTrue(policy.decide(of(NotificationType.BOOKING_CANCELLED), ON, DEFAULTS, true).isEmpty());
        assertTrue(policy.decide(of(NotificationType.PROFILE_UPDATED), ON, DEFAULTS, true).isEmpty());
    }

    @Test
    void sePuedeActivarElAvisoDeLasPropiasAcciones() {
        var prefs = new NotificationPreferences(true, true, true, true);
        assertTrue(policy.decide(of(NotificationType.BOOKING_CREATED), ON, prefs, true).isPresent());
        assertTrue(policy.decide(of(NotificationType.PROFILE_UPDATED), ON, prefs, true).isPresent());
    }

    @Test
    void siOtraPersonaCambiaMiReservaMeAvisanPorDefecto() {
        assertTrue(policy.decide(of(NotificationType.BOOKING_UPDATED), ON, DEFAULTS, false).isPresent());
        assertTrue(policy.decide(of(NotificationType.BOOKING_CANCELLED), ON, DEFAULTS, false).isPresent());
    }

    @Test
    void sePuedenSilenciarLosAvisosDeCambiosAjenos() {
        var prefs = new NotificationPreferences(false, false, true, true);
        assertTrue(policy.decide(of(NotificationType.BOOKING_UPDATED), ON, prefs, false).isEmpty());
    }

    @Test
    void laInvitacionSeQuitaSiLaPersonaNoLaQuiere() {
        var prefs = new NotificationPreferences(true, true, false, true);
        var sent = policy.decide(bookingWithInvite(), ON, prefs, true).orElseThrow();
        assertFalse(sent.hasInvite());
        assertTrue(policy.decide(bookingWithInvite(), ON, NotificationPreferences.DEFAULTS, false).orElseThrow().hasInvite());
    }

    @Test
    void losAvisosDeCuentaYSeguridadNoSePuedenDesactivar() {
        var nothing = new NotificationPreferences(false, false, false, false);
        for (var type : List.of(NotificationType.ACCOUNT_REQUESTED, NotificationType.ACCOUNT_APPROVED,
                NotificationType.ACCOUNT_REJECTED, NotificationType.ACCOUNT_BLOCKED,
                NotificationType.ACCOUNT_REACTIVATED, NotificationType.ACCOUNT_DELETED,
                NotificationType.PASSWORD_CHANGED, NotificationType.PASSWORD_RESET_BY_ADMIN)) {
            assertTrue(policy.decide(of(type), ON, nothing, true).isPresent(), type.name());
            assertTrue(policy.decide(of(type), ON, nothing, false).isPresent(), type.name());
        }
    }

    @Test
    void elAvisoDeSolicitudNuevaDependeDeLosAjustesYDeLaPreferenciaDelGestor() {
        var n = of(NotificationType.ADMIN_NEW_REQUEST);
        assertTrue(policy.decide(n, ON, DEFAULTS, false).isPresent());
        assertTrue(policy.decide(n, ON, new NotificationPreferences(false, true, true, false), false).isEmpty());
        assertTrue(policy.decide(n, new NotificationSettings(true, true, false), DEFAULTS, false).isEmpty());
    }

    @Test
    void elInterruptorGeneralPausaTodo() {
        var off = new NotificationSettings(false, true, true);
        var all = new NotificationPreferences(true, true, true, true);
        for (var type : NotificationType.values()) {
            assertTrue(policy.decide(of(type), off, all, false).isEmpty(), type.name());
        }
    }

    @Test
    void elInterruptorDeReservasApagaSoloLasReservas() {
        var noBookings = new NotificationSettings(true, false, true);
        var all = new NotificationPreferences(true, true, true, true);
        assertTrue(policy.decide(of(NotificationType.BOOKING_CREATED), noBookings, all, true).isEmpty());
        assertTrue(policy.decide(of(NotificationType.ACCOUNT_APPROVED), noBookings, all, false).isPresent());
    }
}
