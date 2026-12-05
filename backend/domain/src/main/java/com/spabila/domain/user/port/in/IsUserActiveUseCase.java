package com.spabila.domain.user.port.in;

public interface IsUserActiveUseCase {

    /** false si el usuario no existe o su cuenta no está activa. */
    boolean execute(long userId);
}
