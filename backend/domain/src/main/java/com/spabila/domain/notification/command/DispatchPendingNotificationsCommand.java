package com.spabila.domain.notification.command;

/** @param batchSize cuántos avisos se toman por pasada */
public record DispatchPendingNotificationsCommand(int batchSize) {
}
