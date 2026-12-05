package com.spabila.persistence.postgres;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Forma en que un aviso se guarda en la bandeja de salida (JSON de tipos simples: texto y números). */
class NotificationPayload {

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public Map<String, String> data;
    public String method;
    public List<Event> events;

    public static class Event {
        public String uid;
        public int sequence;
        public String start;
        public String end;
        public String summary;
        public String location;
        public String description;
    }

    static String toJson(Notification n) {
        var payload = new NotificationPayload();
        payload.data = n.data();
        if (n.hasInvite()) {
            payload.method = n.invite().method().name();
            payload.events = n.invite().events().stream().map(e -> {
                var event = new Event();
                event.uid = e.uid();
                event.sequence = e.sequence();
                event.start = e.start().toString();
                event.end = e.end().toString();
                event.summary = e.summary();
                event.location = e.location();
                event.description = e.description();
                return event;
            }).toList();
        }
        try {
            return JSON.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo guardar el aviso", e);
        }
    }

    static Notification fromJson(NotificationType type, String email, String name, String json) {
        try {
            NotificationPayload payload = JSON.readValue(json, NotificationPayload.class);
            CalendarInvite invite = payload.events == null ? null : new CalendarInvite(
                    CalendarInvite.Method.valueOf(payload.method),
                    payload.events.stream().map(e -> new CalendarEvent(e.uid, e.sequence, Instant.parse(e.start),
                            Instant.parse(e.end), e.summary, e.location, e.description)).toList());
            return new Notification(type, email, name, payload.data, invite);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("El aviso guardado no se puede leer", e);
        }
    }
}
