package com.spabila.config;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.PasswordPolicy;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Crea el primer administrador a partir de variables de entorno, si no existe ya. Su contraseña cumple la misma
 * {@link PasswordPolicy} que las demás: si no la cumple, el arranque falla con el motivo (nunca se escribe la contraseña).
 */
@Component
class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);
    private static final String NAME = "Administrador";

    private final UserPort users;
    private final PasswordHasherPort hasher;
    private final String email;
    private final String password;

    AdminSeeder(UserPort users, PasswordHasherPort hasher,
                @Value("${spabila.admin.email:}") String email,
                @Value("${spabila.admin.password:}") String password) {
        this.users = users;
        this.hasher = hasher;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || password.isEmpty() || users.existsByEmail(email)) {
            return;
        }
        try {
            PasswordPolicy.validate(password, email, NAME);
        } catch (RuleViolationException e) {
            throw new IllegalStateException("SPABILA_ADMIN_PASSWORD no es válida: " + e.getMessage(), e);
        }
        users.create(new User(null, email, NAME, Role.SUPER_ADMIN, UserStatus.ACTIVE), hasher.hash(password));
        log.info("Administrador inicial creado: {}", email);
    }
}
