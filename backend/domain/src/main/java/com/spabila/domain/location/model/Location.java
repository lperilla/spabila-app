package com.spabila.domain.location.model;

import java.time.DateTimeException;
import java.time.ZoneId;

public record Location(Long id, String name, String description, String address, ZoneId timezone, boolean active) {

    public Location {
        name = name == null ? null : name.trim();
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (name.length() > 150) {
            throw new IllegalArgumentException("El nombre es demasiado largo");
        }
        if (timezone == null) {
            throw new IllegalArgumentException("La zona horaria es obligatoria");
        }
        description = blankToNull(description);
        address = blankToNull(address);
    }

    public Location withActive(boolean newActive) {
        return new Location(id, name, description, address, timezone, newActive);
    }

    public Location withDetails(String newName, String newDescription, String newAddress, ZoneId newTimezone) {
        return new Location(id, newName, newDescription, newAddress, newTimezone, active);
    }

    /** @throws IllegalArgumentException si el identificador no es una zona horaria válida */
    public static ZoneId parseZone(String zoneId) {
        try {
            return ZoneId.of(zoneId == null ? "" : zoneId.trim());
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Zona horaria no válida");
        }
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
