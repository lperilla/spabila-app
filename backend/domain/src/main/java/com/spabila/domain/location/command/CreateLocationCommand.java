package com.spabila.domain.location.command;

public record CreateLocationCommand(String name, String description, String address, String timezone) {
}
