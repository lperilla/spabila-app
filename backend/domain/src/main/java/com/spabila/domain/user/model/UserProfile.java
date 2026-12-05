package com.spabila.domain.user.model;

import java.time.Instant;

/** Perfil de una persona: sus datos y, si la tiene, cuándo cambió su foto (sirve de versión para la caché). */
public record UserProfile(User user, Instant photoUpdatedAt) {

    public boolean hasPhoto() {
        return photoUpdatedAt != null;
    }
}
