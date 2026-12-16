package com.spabila.application.user.usecase;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.model.PasswordPolicy;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import com.spabila.domain.user.port.out.CaptchaPort;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

import java.util.Locale;
import java.util.regex.Pattern;

public class RegisterUserService implements RegisterUserUseCase {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserPort users;
    private final PasswordHasherPort hasher;
    private final CaptchaPort captcha;
    private final UnitOfWorkPort unitOfWork;
    private final AccountNotifier notifier;

    public RegisterUserService(UserPort users, PasswordHasherPort hasher, CaptchaPort captcha,
                               UnitOfWorkPort unitOfWork, AccountNotifier notifier) {
        this.users = users;
        this.hasher = hasher;
        this.captcha = captcha;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public User execute(RegisterUserCommand command) {
        // Lo primero y lo más barato de descartar: un bot no llega a gastar BCrypt ni a consultar la base de datos.
        if (captcha.enabled() && !captcha.verify(command.captchaToken())) {
            throw new RuleViolationException("CAPTCHA_FAILED", "No se pudo comprobar que eres una persona. Inténtalo de nuevo");
        }
        String email = command.email() == null ? "" : command.email().trim().toLowerCase(Locale.ROOT);
        if (email.length() > 255 || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Correo electrónico no válido");
        }
        String name = command.fullName() == null ? "" : command.fullName().trim();
        if (name.isEmpty() || name.length() > 150) {
            throw new IllegalArgumentException("El nombre es obligatorio (máximo 150 caracteres)");
        }
        String password = command.password();
        PasswordPolicy.validate(password, email, name);
        if (users.existsByEmail(email)) {
            throw new RuleViolationException("EMAIL_TAKEN", "Ya existe una cuenta con ese correo");
        }
        return unitOfWork.execute(() -> {
            User created = users.create(new User(null, email, name, Role.USER, UserStatus.PENDING), hasher.hash(password));
            notifier.accountRequested(created);
            return created;
        });
    }
}
