package com.spabila.domain.user.port.out;

import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserPort {

    Optional<User> findById(long id);

    /** Para autenticar: devuelve también el hash de la contraseña. La búsqueda no distingue mayúsculas. */
    Optional<UserCredentials> findCredentialsByEmail(String email);

    boolean existsByEmail(String email);

    /**
     * @throws com.spabila.domain.shared.error.RuleViolationException con código EMAIL_TAKEN si el correo ya existe
     */
    User create(User user, String passwordHash);

    /** Actualiza los datos del usuario sin tocar la contraseña. */
    User save(User user);

    /**
     * Cambia solo el hash de la contraseña: es la contraseña propia de la persona, así que quita la marca de temporal.
     * Las sesiones abiertas antes de {@code at} caducan (quien la cambia vuelve a fijar la suya).
     */
    void updatePasswordHash(long userId, String passwordHash, Instant at);

    /** Fija una contraseña temporal: la persona deberá cambiarla y las sesiones anteriores a {@code at} caducan. */
    void resetPassword(long userId, String passwordHash, Instant at);

    /** Borra la cuenta y su foto. Las reservas se borran antes con {@code BookingPort.deleteByUser}. */
    void delete(long userId);

    /** @param status filtro opcional (null = todos) */
    List<User> findAll(UserStatus status);

    List<User> findAllByIds(Collection<Long> ids);
}
