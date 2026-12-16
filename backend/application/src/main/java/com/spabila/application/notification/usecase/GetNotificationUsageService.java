package com.spabila.application.notification.usecase;

import com.spabila.domain.notification.model.NotificationUsage;
import com.spabila.domain.notification.port.in.GetNotificationUsageUseCase;
import com.spabila.domain.notification.port.out.NotificationOutboxPort;

import java.time.Clock;
import java.time.Duration;

public class GetNotificationUsageService implements GetNotificationUsageUseCase {

    private final NotificationOutboxPort outbox;
    private final Clock clock;

    public GetNotificationUsageService(NotificationOutboxPort outbox, Clock clock) {
        this.outbox = outbox;
        this.clock = clock;
    }

    @Override
    public NotificationUsage execute() {
        var now = clock.instant();
        return new NotificationUsage(outbox.countSentSince(now.minus(Duration.ofHours(24))),
                outbox.countSentSince(now.minus(Duration.ofDays(14))));
    }
}
