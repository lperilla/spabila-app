package com.spabila.domain.shared.error;

/** Una regla de negocio impide la operación (entrada válida, pero no permitida). */
public class RuleViolationException extends DomainException {

    public RuleViolationException(String code, String message) {
        super(code, message);
    }
}
