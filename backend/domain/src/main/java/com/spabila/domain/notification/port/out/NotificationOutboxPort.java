package com.spabila.domain.notification.port.out;

import com.spabila.domain.notification.model.Notification;

import java.time.Instant;
import java.util.List;

/** Bandeja de salida: lo que queda por enviar, lo enviado y lo fallido. */
public interface NotificationOutboxPort {

    /** Aviso que se está intentando enviar; {@code attempts} son los intentos ya hechos. */
    record Pending(long id, int attempts, Notification notification) {
    }

    /**
     * Toma hasta {@code limit} avisos pendientes cuya hora ya llegó y los reserva durante {@code lease}, de modo
     * que otro proceso no envíe los mismos a la vez. Si el envío no se confirma, vuelven a estar disponibles.
     */
    List<Pending> claimDue(Instant now, int limit, java.time.Duration lease);

    void markSent(long id, Instant now);

    /** Anota un fallo y programa el siguiente intento; con {@code nextAttempt} nulo no hay más intentos. */
    void markFailed(long id, int attempts, Instant nextAttempt, String error);

    /** Cuántos avisos se han enviado desde {@code since}. */
    long countSentSince(Instant since);

    /** Borra lo enviado antes de {@code before}. Devuelve cuántos avisos borró. */
    int purgeSentBefore(Instant before);
}
