package com.spabila.domain.user.command;

public record ResetUserPasswordCommand(long actorId, long userId) {
}
