package com.spabila.domain.user.command;

public record ChangePasswordCommand(long userId, String currentPassword, String newPassword) {
}
