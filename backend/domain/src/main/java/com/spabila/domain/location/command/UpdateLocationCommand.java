package com.spabila.domain.location.command;

public record UpdateLocationCommand(long id, String name, String description, String address, String timezone) {
}
