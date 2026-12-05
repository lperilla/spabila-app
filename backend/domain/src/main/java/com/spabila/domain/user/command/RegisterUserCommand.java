package com.spabila.domain.user.command;

public record RegisterUserCommand(String email, String fullName, String password) {
}
