package com.spabila.domain.space.command;

public record UpdateSpaceCommand(long id, String name, String description, int capacity, int minBookingMinutes) {
}
