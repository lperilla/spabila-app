package com.spabila.domain.notification.model;

import java.util.List;

/** Invitación de calendario: crear o actualizar eventos ({@code REQUEST}) o cancelarlos ({@code CANCEL}). */
public record CalendarInvite(Method method, List<CalendarEvent> events) {

    public enum Method { REQUEST, CANCEL }

    public CalendarInvite {
        if (method == null || events == null || events.isEmpty()) {
            throw new IllegalArgumentException("La invitación necesita un método y al menos un evento");
        }
        events = List.copyOf(events);
    }
}
