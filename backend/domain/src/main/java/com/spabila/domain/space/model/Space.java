package com.spabila.domain.space.model;

import com.spabila.domain.shared.vo.TimeSlot;

/** {@code id} es null hasta que se persiste. El lugar de un espacio no cambia. */
public record Space(Long id, long locationId, String name, String description,
                    int capacity, boolean active, int minBookingMinutes) {

    public Space {
        name = name == null ? null : name.trim();
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (name.length() > 150) {
            throw new IllegalArgumentException("El nombre es demasiado largo");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("El aforo debe ser positivo");
        }
        if (minBookingMinutes <= 0 || minBookingMinutes % TimeSlot.MINUTES != 0) {
            throw new IllegalArgumentException("La duración mínima debe ser múltiplo de " + TimeSlot.MINUTES + " minutos");
        }
        description = description == null || description.isBlank() ? null : description.trim();
    }

    public Space withActive(boolean newActive) {
        return new Space(id, locationId, name, description, capacity, newActive, minBookingMinutes);
    }

    public Space withDetails(String newName, String newDescription, int newCapacity, int newMinBookingMinutes) {
        return new Space(id, locationId, newName, newDescription, newCapacity, active, newMinBookingMinutes);
    }
}
