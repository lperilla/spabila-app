package com.spabila.domain.user.command;

public record UpdateProfileCommand(long userId, String fullName, String phone, String jobTitle) {
}
