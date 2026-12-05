package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;
import org.junit.jupiter.api.Test;

import static com.spabila.domain.user.model.UserStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    private User user(UserStatus status) {
        return new User(1L, "a@b.es", "Ana", Role.USER, status);
    }

    @Test
    void allowedTransitions() {
        assertEquals(ACTIVE, user(PENDING).withStatus(ACTIVE).status());
        assertEquals(REJECTED, user(PENDING).withStatus(REJECTED).status());
        assertEquals(ACTIVE, user(REJECTED).withStatus(ACTIVE).status());
        assertEquals(BLOCKED, user(ACTIVE).withStatus(BLOCKED).status());
        assertEquals(ACTIVE, user(BLOCKED).withStatus(ACTIVE).status());
    }

    @Test
    void forbiddenTransitions() {
        assertThrows(RuleViolationException.class, () -> user(PENDING).withStatus(BLOCKED));
        assertThrows(RuleViolationException.class, () -> user(ACTIVE).withStatus(PENDING));
        assertThrows(RuleViolationException.class, () -> user(ACTIVE).withStatus(ACTIVE));
        assertThrows(RuleViolationException.class, () -> user(BLOCKED).withStatus(REJECTED));
    }

    @Test
    void onlyActiveUsersAreActive() {
        assertTrue(user(ACTIVE).isActive());
        assertFalse(user(PENDING).isActive());
        assertFalse(user(BLOCKED).isActive());
        assertFalse(user(REJECTED).isActive());
    }

    @Test
    void withProfileChangesOnlyEditableData() {
        User changed = user(ACTIVE).withProfile("  Ana María ", " 600 000 000 ", "  ");
        assertEquals("Ana María", changed.fullName());
        assertEquals("600 000 000", changed.phone());
        assertNull(changed.jobTitle());
        assertEquals("a@b.es", changed.email());
        assertEquals(Role.USER, changed.role());
        assertEquals(ACTIVE, changed.status());
    }

    @Test
    void withProfileValidatesLengths() {
        assertThrows(IllegalArgumentException.class, () -> user(ACTIVE).withProfile(" ", null, null));
        assertThrows(IllegalArgumentException.class, () -> user(ACTIVE).withProfile("x".repeat(151), null, null));
        assertThrows(IllegalArgumentException.class, () -> user(ACTIVE).withProfile("Ana", "1".repeat(31), null));
        assertThrows(IllegalArgumentException.class, () -> user(ACTIVE).withProfile("Ana", null, "c".repeat(101)));
    }

    @Test
    void statusChangeKeepsProfileData() {
        User withData = user(PENDING).withProfile("Ana", "600", "Jefa");
        assertEquals("Jefa", withData.withStatus(ACTIVE).jobTitle());
    }
}
