package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

import java.util.Locale;
import java.util.regex.Pattern;

public class RegisterUserService implements RegisterUserUseCase {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD = 8;
    private static final int MAX_PASSWORD = 72; // límite de bcrypt

    private final UserPort users;
    private final PasswordHasherPort hasher;

    public RegisterUserService(UserPort users, PasswordHasherPort hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    @Override
    public User execute(RegisterUserCommand command) {
        String email = command.email() == null ? "" : command.email().trim().toLowerCase(Locale.ROOT);
        if (email.length() > 255 || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Correo electrónico no válido");
        }
        String name = command.fullName() == null ? "" : command.fullName().trim();
        if (name.isEmpty() || name.length() > 150) {
            throw new IllegalArgumentException("El nombre es obligatorio (máximo 150 caracteres)");
        }
        String password = command.password();
        if (password == null || password.length() < MIN_PASSWORD || password.length() > MAX_PASSWORD) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener entre " + MIN_PASSWORD + " y " + MAX_PASSWORD + " caracteres");
        }
        if (users.existsByEmail(email)) {
            throw new RuleViolationException("EMAIL_TAKEN", "Ya existe una cuenta con ese correo");
        }
        return users.create(new User(null, email, name, Role.USER, UserStatus.PENDING), hasher.hash(password));
    }
}
