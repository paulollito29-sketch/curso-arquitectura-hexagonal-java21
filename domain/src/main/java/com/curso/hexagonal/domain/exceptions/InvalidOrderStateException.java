package com.curso.hexagonal.domain.exceptions;

public class InvalidOrderStateException extends DomainException {
    public InvalidOrderStateException(String message) {
        super("INVALID_ORDER_STATE", message);
    }
}
