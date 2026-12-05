package com.spabila.config;

import com.spabila.domain.notification.command.DispatchPendingNotificationsCommand;
import com.spabila.domain.notification.port.in.DispatchPendingNotificationsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Vacía la bandeja de salida cada 30 segundos. Un fallo aquí nunca debe parar el hilo programado. */
@Component
@EnableScheduling
class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);
    private static final int BATCH = 20;

    private final DispatchPendingNotificationsUseCase dispatch;

    NotificationScheduler(DispatchPendingNotificationsUseCase dispatch) {
        this.dispatch = dispatch;
    }

    @Scheduled(initialDelay = 15_000, fixedDelay = 30_000)
    void run() {
        try {
            int sent = dispatch.execute(new DispatchPendingNotificationsCommand(BATCH));
            if (sent > 0) {
                log.info("Avisos enviados: {}", sent);
            }
        } catch (RuntimeException e) {
            // Sin datos del aviso (correo, contenido): solo el tipo de error.
            log.warn("No se pudo vaciar la bandeja de salida: {}", e.getClass().getSimpleName());
        }
    }
}
