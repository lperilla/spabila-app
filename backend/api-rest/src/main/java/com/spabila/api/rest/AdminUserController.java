package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.domain.user.command.ChangeUserStatusCommand;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
class AdminUserController {

    record UserDto(long id, String email, String fullName, String role, String status) {

        static UserDto from(User u) {
            return new UserDto(u.id(), u.email(), u.fullName(), u.role().name(), u.status().name());
        }
    }

    record StatusRequest(@NotNull UserStatus status) {
    }

    private final ListUsersUseCase listUsers;
    private final ChangeUserStatusUseCase changeUserStatus;

    AdminUserController(ListUsersUseCase listUsers, ChangeUserStatusUseCase changeUserStatus) {
        this.listUsers = listUsers;
        this.changeUserStatus = changeUserStatus;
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
}
