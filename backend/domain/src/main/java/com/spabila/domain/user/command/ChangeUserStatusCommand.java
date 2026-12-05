package com.spabila.domain.user.command;

import com.spabila.domain.user.model.UserStatus;

public record ChangeUserStatusCommand(long actorId, long userId, UserStatus status) {
}
