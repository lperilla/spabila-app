package com.spabila.domain.booking.model;

import com.spabila.domain.shared.vo.TimeInterval;

/** Una fecha de la serie y lo que pasaría con ella. {@code bookingId} es null si aún no existe; {@code code} solo en CONFLICT. */
public record SeriesPreviewItem(Long bookingId, TimeInterval interval, PreviewState state, String code) {

    public boolean skippable() {
        return state == PreviewState.CONFLICT && ConflictPolicy.isSkippable(code);
    }
}
