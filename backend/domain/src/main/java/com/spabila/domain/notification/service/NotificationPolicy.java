package com.spabila.domain.notification.service;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationType;

import java.util.Optional;

/**
 * Decide si un aviso se envía y con qué contenido, según los ajustes globales y las preferencias del destinatario.
 * Los avisos de cuenta y seguridad solo los detiene el interruptor general.
 */
public final class NotificationPolicy {

    /**
     * @param byRecipient el hecho lo provocó el propio destinatario (p. ej. creó su reserva)
     * @return el aviso a encolar (sin invitación si la persona no la quiere) o vacío si no se envía
     */
    public Optional<Notification> decide(Notification notification, NotificationSettings settings,
                                         NotificationPreferences preferences, boolean byRecipient) {
        if (!settings.emailsEnabled() || !allowed(notification.type(), settings, preferences, byRecipient)) {
            return Optional.empty();
        }
        boolean booking = isBooking(notification.type());
        return Optional.of(booking && !preferences.attachInvite() ? notification.withoutInvite() : notification);
    }

    private boolean allowed(NotificationType type, NotificationSettings settings, NotificationPreferences preferences,
                            boolean byRecipient) {
        if (isBooking(type)) {
            return settings.bookingsEnabled() && (byRecipient ? preferences.notifyOwnActions() : preferences.notifyBookings());
        }
        return switch (type) {
            case ADMIN_NEW_REQUEST -> settings.adminAlertsEnabled() && preferences.notifyAdminAlerts();
            case PROFILE_UPDATED -> preferences.notifyOwnActions();
            default -> true; // cuenta y seguridad: siempre
        };
    }

    private static boolean isBooking(NotificationType type) {
        return type == NotificationType.BOOKING_CREATED || type == NotificationType.BOOKING_SERIES_CREATED
                || type == NotificationType.BOOKING_UPDATED || type == NotificationType.BOOKING_CANCELLED;
    }
}
