package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.domain.user.command.ChangeUserRoleCommand;
import com.spabila.domain.user.command.ChangeUserStatusCommand;
import com.spabila.domain.user.command.DeleteUserCommand;
import com.spabila.domain.user.command.ResetUserPasswordCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.ChangeUserRoleUseCase;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.DeleteUserUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import com.spabila.domain.user.port.in.ResetUserPasswordUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
class AdminUserController {

    record RoleRequest(@NotNull Role role) {
    }

    record UserDto(long id, String email, String fullName, String role, String status) {

        static UserDto from(User u) {
            return new UserDto(u.id(), u.email(), u.fullName(), u.role().name(), u.status().name());
        }
    }

    record StatusRequest(@NotNull UserStatus status) {
    }

    record TemporaryPasswordDto(String temporaryPassword) {
    }

    private final ListUsersUseCase listUsers;
    private final ChangeUserStatusUseCase changeUserStatus;
    private final ChangeUserRoleUseCase changeUserRole;
    private final DeleteUserUseCase deleteUser;
    private final ResetUserPasswordUseCase resetUserPassword;

    AdminUserController(ListUsersUseCase listUsers, ChangeUserStatusUseCase changeUserStatus,
                        ChangeUserRoleUseCase changeUserRole, DeleteUserUseCase deleteUser,
                        ResetUserPasswordUseCase resetUserPassword) {
        this.listUsers = listUsers;
        this.changeUserStatus = changeUserStatus;
        this.changeUserRole = changeUserRole;
        this.deleteUser = deleteUser;
        this.resetUserPassword = resetUserPassword;
    }

    @GetMapping
    List<UserDto> list(@RequestParam(required = false) UserStatus status) {
        return listUsers.execute(status).stream().map(UserDto::from).toList();
    }

    @PostMapping("/{id}/status")
    UserDto changeStatus(@AuthenticationPrincipal AppPrincipal actor, @PathVariable long id,
                         @Valid @RequestBody StatusRequest request) {
        return UserDto.from(changeUserStatus.execute(new ChangeUserStatusCommand(actor.id(), id, request.status())));
    }

    /** Solo el superadministrador (SecurityConfig y el caso de uso): hace gestor a un usuario o lo devuelve a usuario. */
    @PostMapping("/{id}/role")
    UserDto changeRole(@AuthenticationPrincipal AppPrincipal actor, @PathVariable long id,
                       @Valid @RequestBody RoleRequest request) {
        return UserDto.from(changeUserRole.execute(new ChangeUserRoleCommand(actor.id(), id, request.role())));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal AppPrincipal actor, @PathVariable long id) {
        deleteUser.execute(new DeleteUserCommand(actor.id(), id));
    }

    /** La contraseña temporal solo viaja en esta respuesta: no se guarda ni se envía por correo. */
    @PostMapping("/{id}/password-reset")
    ResponseEntity<TemporaryPasswordDto> resetPassword(@AuthenticationPrincipal AppPrincipal actor,
                                                       @PathVariable long id) {
        String temporary = resetUserPassword.execute(new ResetUserPasswordCommand(actor.id(), id));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new TemporaryPasswordDto(temporary));
    }
}
