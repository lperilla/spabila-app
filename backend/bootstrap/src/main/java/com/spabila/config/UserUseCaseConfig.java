package com.spabila.config;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.application.user.usecase.AuthenticateUserService;
import com.spabila.application.user.usecase.ChangePasswordService;
import com.spabila.application.user.usecase.GetMyProfileService;
import com.spabila.application.user.usecase.GetProfilePhotoService;
import com.spabila.application.user.usecase.RemoveProfilePhotoService;
import com.spabila.application.user.usecase.SetProfilePhotoService;
import com.spabila.application.user.usecase.UpdateProfileService;
import com.spabila.application.user.usecase.ChangeUserRoleService;
import com.spabila.application.user.usecase.ChangeUserStatusService;
import com.spabila.application.user.usecase.DeleteUserService;
import com.spabila.application.user.usecase.GetUserAccessService;
import com.spabila.application.user.usecase.DeleteLoginAttemptsService;
import com.spabila.application.user.usecase.SearchLoginAttemptsService;
import com.spabila.application.user.usecase.ListUsersService;
import com.spabila.application.user.usecase.GetCaptchaConfigService;
import com.spabila.application.user.usecase.RegisterUserService;
import com.spabila.application.user.usecase.ResetUserPasswordService;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.in.ChangePasswordUseCase;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.in.GetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.RemoveProfilePhotoUseCase;
import com.spabila.domain.user.port.in.SetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.UpdateProfileUseCase;
import com.spabila.domain.user.port.in.ChangeUserRoleUseCase;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.DeleteUserUseCase;
import com.spabila.domain.user.port.in.GetUserAccessUseCase;
import com.spabila.domain.user.port.in.DeleteLoginAttemptsUseCase;
import com.spabila.domain.user.port.in.SearchLoginAttemptsUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import com.spabila.domain.user.port.in.GetCaptchaConfigUseCase;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import com.spabila.domain.user.port.in.ResetUserPasswordUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.user.port.out.CaptchaPort;
import com.spabila.domain.user.port.out.LoginAttemptPort;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.SecureRandom;
import java.time.Clock;

@Configuration
class UserUseCaseConfig {

    @Bean
    RegisterUserUseCase registerUser(UserPort users, PasswordHasherPort hasher, CaptchaPort captcha,
                                     UnitOfWorkPort unitOfWork, AccountNotifier notifier) {
        return new RegisterUserService(users, hasher, captcha, unitOfWork, notifier);
    }

    @Bean
    GetCaptchaConfigUseCase getCaptchaConfig(CaptchaPort captcha) {
        return new GetCaptchaConfigService(captcha);
    }

    @Bean
    AuthenticateUserUseCase authenticateUser(UserPort users, PasswordHasherPort hasher, LoginAttemptPort attempts,
                                             Clock clock) {
        return new AuthenticateUserService(users, hasher, attempts, clock);
    }

    @Bean
    SearchLoginAttemptsUseCase searchLoginAttempts(LoginAttemptPort attempts, Clock clock) {
        return new SearchLoginAttemptsService(attempts, clock);
    }

    @Bean
    DeleteLoginAttemptsUseCase deleteLoginAttempts(LoginAttemptPort attempts, Clock clock) {
        return new DeleteLoginAttemptsService(attempts, clock);
    }

    @Bean
    ListUsersUseCase listUsers(UserPort users) {
        return new ListUsersService(users);
    }

    @Bean
    ChangeUserStatusUseCase changeUserStatus(UserPort users, UnitOfWorkPort unitOfWork, AccountNotifier notifier) {
        return new ChangeUserStatusService(users, unitOfWork, notifier);
    }

    @Bean
    ChangeUserRoleUseCase changeUserRole(UserPort users) {
        return new ChangeUserRoleService(users);
    }

    @Bean
    DeleteUserUseCase deleteUser(UserPort users, BookingPort bookings, UnitOfWorkPort unitOfWork,
                                 AccountNotifier notifier) {
        return new DeleteUserService(users, bookings, unitOfWork, notifier);
    }

    @Bean
    ResetUserPasswordUseCase resetUserPassword(UserPort users, PasswordHasherPort hasher, UnitOfWorkPort unitOfWork,
                                               AccountNotifier notifier, Clock clock) {
        return new ResetUserPasswordService(users, hasher, unitOfWork, notifier, clock, new SecureRandom());
    }

    @Bean
    GetUserAccessUseCase getUserAccess(UserPort users) {
        return new GetUserAccessService(users);
    }

    @Bean
    GetMyProfileUseCase getMyProfile(UserPort users, UserPhotoPort photos) {
        return new GetMyProfileService(users, photos);
    }

    @Bean
    UpdateProfileUseCase updateProfile(UserPort users, UserPhotoPort photos, UnitOfWorkPort unitOfWork,
                                       AccountNotifier notifier) {
        return new UpdateProfileService(users, photos, unitOfWork, notifier);
    }

    @Bean
    ChangePasswordUseCase changePassword(UserPort users, PasswordHasherPort hasher, Clock clock,
                                         UnitOfWorkPort unitOfWork, AccountNotifier notifier) {
        return new ChangePasswordService(users, hasher, clock, unitOfWork, notifier);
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
