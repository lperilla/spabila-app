package com.spabila.domain.user.command;

/** {@code captchaToken}: resultado del captcha del navegador; solo se exige si el captcha está activado. */
public record RegisterUserCommand(String email, String fullName, String password, String captchaToken) {
}
