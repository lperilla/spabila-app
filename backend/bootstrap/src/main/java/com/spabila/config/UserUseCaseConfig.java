package com.spabila.config;

import com.spabila.application.user.usecase.AuthenticateUserService;
import com.spabila.application.user.usecase.ChangePasswordService;
import com.spabila.application.user.usecase.GetMyProfileService;
import com.spabila.application.user.usecase.GetProfilePhotoService;
import com.spabila.application.user.usecase.RemoveProfilePhotoService;
import com.spabila.application.user.usecase.SetProfilePhotoService;
import com.spabila.application.user.usecase.UpdateProfileService;
import com.spabila.application.user.usecase.ChangeUserStatusService;
import com.spabila.application.user.usecase.IsUserActiveService;
import com.spabila.application.user.usecase.ListUsersService;
import com.spabila.application.user.usecase.RegisterUserService;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.in.ChangePasswordUseCase;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.in.GetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.RemoveProfilePhotoUseCase;
import com.spabila.domain.user.port.in.SetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.UpdateProfileUseCase;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.IsUserActiveUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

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

    @Bean
    GetMyProfileUseCase getMyProfile(UserPort users, UserPhotoPort photos) {
        return new GetMyProfileService(users, photos);
    }

    @Bean
    UpdateProfileUseCase updateProfile(UserPort users, UserPhotoPort photos) {
        return new UpdateProfileService(users, photos);
    }

    @Bean
    ChangePasswordUseCase changePassword(UserPort users, PasswordHasherPort hasher) {
        return new ChangePasswordService(users, hasher);
    }

    @Bean
    SetProfilePhotoUseCase setProfilePhoto(UserPort users, UserPhotoPort photos, Clock clock) {
        return new SetProfilePhotoService(users, photos, clock);
    }

    @Bean
    RemoveProfilePhotoUseCase removeProfilePhoto(UserPort users, UserPhotoPort photos) {
        return new RemoveProfilePhotoService(users, photos);
    }

    @Bean
    GetProfilePhotoUseCase getProfilePhoto(UserPort users, UserPhotoPort photos) {
        return new GetProfilePhotoService(users, photos);
    }
}
