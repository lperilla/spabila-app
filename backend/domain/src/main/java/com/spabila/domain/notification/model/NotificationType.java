package com.spabila.domain.notification.model;

/** Hechos que se avisan por correo. El texto de cada uno lo decide el adaptador de envío. */
public enum NotificationType {
    ACCOUNT_REQUESTED,
    ADMIN_NEW_REQUEST,
    ACCOUNT_APPROVED,
    ACCOUNT_REJECTED,
    ACCOUNT_BLOCKED,
    ACCOUNT_REACTIVATED,
    PASSWORD_CHANGED,
    PASSWORD_RESET_BY_ADMIN,
    ACCOUNT_DELETED,
    PROFILE_UPDATED,
    BOOKING_CREATED,
    BOOKING_SERIES_CREATED,
    BOOKING_UPDATED,
    BOOKING_CANCELLED
}
