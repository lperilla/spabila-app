package com.spabila.domain.user.model;

/** Usuario junto con su hash de contraseña. Solo se usa para autenticar; nunca sale hacia la API. */
public record UserCredentials(User user, String passwordHash) {
}
