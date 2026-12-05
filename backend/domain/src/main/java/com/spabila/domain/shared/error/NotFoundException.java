package com.spabila.domain.shared.error;

public class NotFoundException extends DomainException {

    public NotFoundException(String what, long id) {
        super("NOT_FOUND", what + " " + id + " not found");
    }
}
