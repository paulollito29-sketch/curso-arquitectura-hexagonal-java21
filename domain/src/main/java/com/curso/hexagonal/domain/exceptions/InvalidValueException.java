package com.curso.hexagonal.domain.exceptions;

public class InvalidValueException extends DomainException {
    public InvalidValueException(String message) {
        super("INVALID_VALUE", message);
    }
}
