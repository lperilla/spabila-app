package com.spabila.domain.notification.model;

/** Cuántos correos se han enviado: en las últimas 24 horas y en los últimos 14 días (lo que conserva la bandeja). */
public record NotificationUsage(long sentLast24Hours, long sentLast14Days) {
}
