package com.spabila.domain.user.command;

public record AuthenticateUserCommand(String email, String password) {
}
