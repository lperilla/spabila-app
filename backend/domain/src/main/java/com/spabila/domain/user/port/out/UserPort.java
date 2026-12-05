package com.spabila.domain.user.port.out;

import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;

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

    /** Cambia solo el hash de la contraseña. */
    void updatePasswordHash(long userId, String passwordHash);

    /** @param status filtro opcional (null = todos) */
    List<User> findAll(UserStatus status);

    List<User> findAllByIds(Collection<Long> ids);
}
