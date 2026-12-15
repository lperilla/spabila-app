package com.spabila.domain.user.port.out;

import com.spabila.domain.user.model.LoginAttempt;

import java.time.Instant;
import java.util.Optional;

/** Registro de intentos de acceso fallidos, por correo ya normalizado (minúsculas y sin espacios). */
public interface LoginAttemptPort {

    Optional<LoginAttempt> find(String email);

    void save(LoginAttempt attempt);

    /** Olvida los fallos de un correo (acceso correcto). No falla si no había. */
    void clear(String email);

    /** Elimina los registros cuyo último fallo es anterior al límite. */
    void deleteLastFailureBefore(Instant limit);
}
