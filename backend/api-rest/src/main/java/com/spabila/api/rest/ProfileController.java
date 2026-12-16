package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.api.rest.security.SessionKeys;
import com.spabila.domain.user.command.ChangePasswordCommand;
import com.spabila.domain.user.command.GetMyProfileQuery;
import com.spabila.domain.user.command.GetProfilePhotoQuery;
import com.spabila.domain.user.command.RemoveProfilePhotoCommand;
import com.spabila.domain.user.command.SetProfilePhotoCommand;
import com.spabila.domain.user.command.UpdateProfileCommand;
import com.spabila.domain.user.model.ProfilePhoto;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.ChangePasswordUseCase;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.in.GetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.RemoveProfilePhotoUseCase;
import com.spabila.domain.user.port.in.SetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.UpdateProfileUseCase;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

@RestController
class ProfileController {

    record UpdateProfileRequest(@NotBlank @Size(max = 150) String fullName,
                                @Size(max = 30) String phone,
                                @Size(max = 100) String jobTitle) {
    }

    record ChangePasswordRequest(@NotBlank @Size(max = 72) String currentPassword,
                                 @NotBlank @Size(max = 72) String newPassword) {
    }

    /** Todo lo que la persona ve de sí misma. {@code photoVersion} cambia al cambiar la foto (sirve para la caché). */
    record ProfileResponse(long id, String email, String fullName, String phone, String jobTitle, String role,
                           boolean hasPhoto, Long photoVersion) {

        static ProfileResponse from(UserProfile profile) {
            var user = profile.user();
            return new ProfileResponse(user.id(), user.email(), user.fullName(), user.phone(), user.jobTitle(),
                    user.role().name(), profile.hasPhoto(),
                    profile.hasPhoto() ? profile.photoUpdatedAt().toEpochMilli() : null);
        }
    }

    private final GetMyProfileUseCase getMyProfile;
    private final UpdateProfileUseCase updateProfile;
    private final ChangePasswordUseCase changePassword;
    private final SetProfilePhotoUseCase setProfilePhoto;
    private final RemoveProfilePhotoUseCase removeProfilePhoto;
    private final GetProfilePhotoUseCase getProfilePhoto;

    ProfileController(GetMyProfileUseCase getMyProfile, UpdateProfileUseCase updateProfile,
                      ChangePasswordUseCase changePassword, SetProfilePhotoUseCase setProfilePhoto,
                      RemoveProfilePhotoUseCase removeProfilePhoto, GetProfilePhotoUseCase getProfilePhoto) {
        this.getMyProfile = getMyProfile;
        this.updateProfile = updateProfile;
        this.changePassword = changePassword;
        this.setProfilePhoto = setProfilePhoto;
        this.removeProfilePhoto = removeProfilePhoto;
        this.getProfilePhoto = getProfilePhoto;
    }

    @GetMapping("/api/profile")
    ProfileResponse get(@AuthenticationPrincipal AppPrincipal user) {
        return ProfileResponse.from(getMyProfile.execute(new GetMyProfileQuery(user.id())));
    }

    @PutMapping("/api/profile")
    ProfileResponse update(@AuthenticationPrincipal AppPrincipal user, @Valid @RequestBody UpdateProfileRequest request) {
        return ProfileResponse.from(updateProfile.execute(
                new UpdateProfileCommand(user.id(), request.fullName(), request.phone(), request.jobTitle())));
    }

    @PutMapping("/api/profile/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void password(@AuthenticationPrincipal AppPrincipal user, @Valid @RequestBody ChangePasswordRequest request,
                  HttpSession session) {
        changePassword.execute(new ChangePasswordCommand(user.id(), request.currentPassword(), request.newPassword()));
        // El cambio cierra las demás sesiones de la cuenta (las abiertas antes); esta sigue, con su acceso renovado.
        session.setAttribute(SessionKeys.LOGIN_AT, Instant.now());
    }

    @PutMapping(value = "/api/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ProfileResponse setPhoto(@AuthenticationPrincipal AppPrincipal user, @RequestParam("file") MultipartFile file)
            throws IOException {
        return ProfileResponse.from(setProfilePhoto.execute(new SetProfilePhotoCommand(user.id(), file.getBytes())));
    }

    @DeleteMapping("/api/profile/photo")
    ProfileResponse removePhoto(@AuthenticationPrincipal AppPrincipal user) {
        return ProfileResponse.from(removeProfilePhoto.execute(new RemoveProfilePhotoCommand(user.id())));
    }

    /** Solo la propia persona o un administrador (lo decide el caso de uso). */
    @GetMapping("/api/users/{userId}/photo")
    ResponseEntity<byte[]> photo(@AuthenticationPrincipal AppPrincipal user, @PathVariable long userId) {
        ProfilePhoto photo = getProfilePhoto.execute(new GetProfilePhotoQuery(user.id(), userId));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .eTag("\"" + photo.updatedAt().toEpochMilli() + "\"")
                .body(photo.data());
    }
}
