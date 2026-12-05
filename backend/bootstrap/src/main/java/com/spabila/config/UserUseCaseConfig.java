package com.spabila.config;

import com.spabila.application.user.usecase.AuthenticateUserService;
import com.spabila.application.user.usecase.ChangeUserStatusService;
import com.spabila.application.user.usecase.IsUserActiveService;
import com.spabila.application.user.usecase.ListUsersService;
import com.spabila.application.user.usecase.RegisterUserService;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.IsUserActiveUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class UserUseCaseConfig {

    @Bean
    RegisterUserUseCase registerUser(UserPort users, PasswordHasherPort hasher) {
        return new RegisterUserService(users, hasher);
    }

    @Bean
    AuthenticateUserUseCase authenticateUser(UserPort users, PasswordHasherPort hasher) {
        return new AuthenticateUserService(users, hasher);
    }

    @Bean
    ListUsersUseCase listUsers(UserPort users) {
        return new ListUsersService(users);
    }

    @Bean
    ChangeUserStatusUseCase changeUserStatus(UserPort users) {
        return new ChangeUserStatusService(users);
    }

    @Bean
    IsUserActiveUseCase isUserActive(UserPort users) {
        return new IsUserActiveService(users);
    }
}
