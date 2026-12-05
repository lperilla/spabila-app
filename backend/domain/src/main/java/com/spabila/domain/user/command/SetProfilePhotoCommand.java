package com.spabila.domain.user.command;

public record SetProfilePhotoCommand(long userId, byte[] data) {
}
