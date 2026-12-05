package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.user.command.*;
import com.spabila.domain.user.model.ProfilePhoto;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfileServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    private final UserPort users = mock(UserPort.class);
    private final UserPhotoPort photos = mock(UserPhotoPort.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final User ana = new User(1L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);
    private final User admin = new User(2L, "ad@a.es", "Admin", Role.ADMIN, UserStatus.ACTIVE);
    private final User otro = new User(3L, "ot@a.es", "Otro", Role.USER, UserStatus.ACTIVE);

    private final NotificationPort notifications = mock(NotificationPort.class);

    private UpdateProfileService updateProfile() {
        return new UpdateProfileService(users, photos, com.spabila.application.notification.NotificationFixtures.directUnitOfWork(),
                com.spabila.application.notification.NotificationFixtures.accountNotifier(users, notifications, clock));
    }

    @BeforeEach
    void setUp() {
        when(users.findById(1L)).thenReturn(Optional.of(ana));
        when(users.findById(2L)).thenReturn(Optional.of(admin));
        when(users.findById(3L)).thenReturn(Optional.of(otro));
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
        when(photos.findUpdatedAt(anyLong())).thenReturn(Optional.empty());
    }

    @Test
    void profileReportsWhetherThereIsAPhoto() {
        when(photos.findUpdatedAt(1L)).thenReturn(Optional.of(NOW));
        var profile = new GetMyProfileService(users, photos).execute(new GetMyProfileQuery(1L));
        assertTrue(profile.hasPhoto());
        assertEquals(NOW, profile.photoUpdatedAt());
    }

    @Test
    void unknownUserIsNotFound() {
        assertThrows(NotFoundException.class, () -> new GetMyProfileService(users, photos).execute(new GetMyProfileQuery(99L)));
    }

    @Test
    void updatesNamePhoneAndJobTitleButNotEmailRoleOrStatus() {
        var profile = updateProfile()
                .execute(new UpdateProfileCommand(1L, " Ana María ", "600 111 222", "Coordinadora"));
        assertEquals("Ana María", profile.user().fullName());
        assertEquals("600 111 222", profile.user().phone());
        assertEquals("Coordinadora", profile.user().jobTitle());
        assertEquals("ana@a.es", profile.user().email());
        assertEquals(Role.USER, profile.user().role());
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class,
                () -> updateProfile().execute(new UpdateProfileCommand(1L, "  ", null, null)));
        verify(users, never()).save(any());
    }

    @Test
    void storesAValidPhotoWithTheClockTime() {
        var profile = new SetProfilePhotoService(users, photos, clock).execute(new SetProfilePhotoCommand(1L, PNG));
        assertEquals(NOW, profile.photoUpdatedAt());
        verify(photos).save(1L, new ProfilePhoto("image/png", PNG, NOW));
    }

    @Test
    void rejectsFilesThatAreNotImages() {
        var e = assertThrows(RuleViolationException.class, () -> new SetProfilePhotoService(users, photos, clock)
                .execute(new SetProfilePhotoCommand(1L, "no soy una imagen".getBytes())));
        assertEquals("INVALID_PHOTO", e.code());
        verify(photos, never()).save(anyLong(), any());
    }

    @Test
    void removesThePhoto() {
        var profile = new RemoveProfilePhotoService(users, photos).execute(new RemoveProfilePhotoCommand(1L));
        assertFalse(profile.hasPhoto());
        verify(photos).delete(1L);
    }

    @Test
    void ownerAndAdminSeeThePhotoButOthersDoNot() {
        var stored = new ProfilePhoto("image/png", PNG, NOW);
        when(photos.find(1L)).thenReturn(Optional.of(stored));
        var service = new GetProfilePhotoService(users, photos);

        assertEquals(stored, service.execute(new GetProfilePhotoQuery(1L, 1L)));
        assertEquals(stored, service.execute(new GetProfilePhotoQuery(2L, 1L)));
        var e = assertThrows(RuleViolationException.class, () -> service.execute(new GetProfilePhotoQuery(3L, 1L)));
        assertEquals("NOT_OWNER", e.code());
    }

    @Test
    void missingPhotoIsNotFound() {
        when(photos.find(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> new GetProfilePhotoService(users, photos).execute(new GetProfilePhotoQuery(1L, 1L)));
    }

    @Test
    void updatingTheProfileSendsOneNoticeAndNotingChangedSendsNone() {
        updateProfile().execute(new UpdateProfileCommand(1L, "Ana María", "600", null));
        var sent = com.spabila.application.notification.NotificationFixtures.enqueued(notifications);
        assertEquals(1, sent.size());
        assertEquals(NotificationType.PROFILE_UPDATED, sent.get(0).type());
        assertEquals("ana@a.es", sent.get(0).recipientEmail());

        reset(notifications);
        updateProfile().execute(new UpdateProfileCommand(1L, "Ana", null, null)); // mismos datos que ya tenía
        verifyNoInteractions(notifications);
    }

    @Test
    void anInvalidProfileSendsNothing() {
        assertThrows(IllegalArgumentException.class, () -> updateProfile().execute(new UpdateProfileCommand(1L, " ", null, null)));
        verifyNoInteractions(notifications);
    }
}
