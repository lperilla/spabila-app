package com.spabila.domain.space.command;

public record CreateSpaceCommand(long locationId, String name, String description,
                                 int capacity, int minBookingMinutes) {
}
