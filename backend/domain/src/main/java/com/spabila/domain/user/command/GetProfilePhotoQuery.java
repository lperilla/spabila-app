package com.spabila.domain.user.command;

/** @param requesterId quien pide la foto; solo la ve ella misma o un administrador */
public record GetProfilePhotoQuery(long requesterId, long userId) {
}
