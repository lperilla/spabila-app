package com.spabila.domain.booking.model;

import java.util.List;

/** Resultado, sin guardar nada, de aplicar un cambio a una serie: una entrada por fecha, por orden de inicio. */
public record SeriesPreview(List<SeriesPreviewItem> items) {

    public SeriesPreview {
        items = List.copyOf(items);
    }

    public boolean hasConflicts() {
        return items.stream().anyMatch(i -> i.state() == PreviewState.CONFLICT);
    }

    /** ¿Hay algún conflicto que ninguna política puede omitir? */
    public boolean hasBlockingConflicts() {
        return items.stream().anyMatch(i -> i.state() == PreviewState.CONFLICT && !i.skippable());
    }
}
