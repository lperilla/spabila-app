package com.spabila.domain.notification.port.in;

import com.spabila.domain.notification.command.DispatchPendingNotificationsCommand;

public interface DispatchPendingNotificationsUseCase {

    /** @return cuántos avisos se enviaron en esta pasada */
    int execute(DispatchPendingNotificationsCommand command);
}
