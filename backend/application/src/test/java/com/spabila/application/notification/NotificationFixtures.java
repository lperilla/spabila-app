package com.spabila.application.notification;

import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.notification.service.NotificationFactory;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.port.out.UserPort;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.util.List;

import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;

/** Piezas comunes de los tests de servicios que emiten avisos. */
public final class NotificationFixtures {

    private NotificationFixtures() {
    }

    /** Unidad de trabajo que ejecuta tal cual, sin transacción (la transacción real se prueba en persistencia). */
    public static UnitOfWorkPort directUnitOfWork() {
        return new UnitOfWorkPort() {
            @Override
            public <T> T execute(java.util.function.Supplier<T> work) {
                return work.get();
            }
        };
    }

    public static BookingNotifier bookingNotifier(UserPort users, SpacePort spaces, LocationPort locations,
                                                  NotificationPort notifications, Clock clock) {
        return new BookingNotifier(users, spaces, locations, notifications, new NotificationFactory(clock));
    }

    public static AccountNotifier accountNotifier(UserPort users, NotificationPort notifications, Clock clock) {
        return new AccountNotifier(users, notifications, new NotificationFactory(clock));
    }

    /** Todos los avisos que el servicio dejó en la bandeja, en orden. */
    public static List<Notification> enqueued(NotificationPort notifications) {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notifications, atLeast(0)).enqueue(captor.capture());
        return captor.getAllValues();
    }
}
