package com.spabila.domain.user.command;

import com.spabila.domain.user.model.Role;

public record ChangeUserRoleCommand(long actorId, long userId, Role role) {
}
