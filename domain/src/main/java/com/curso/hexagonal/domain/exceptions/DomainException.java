package com.curso.hexagonal.domain.exceptions;

/**
 * Excepción base para todos los errores originados en el dominio de negocio.
 * En Arquitectura Hexagonal, el dominio nunca lanza excepciones específicas de frameworks
 * (como DataAccessException o SQLException), sino errores que modelan reglas de negocio.
 */
public abstract class DomainException extends RuntimeException {

    private final String errorCode;

    protected DomainException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
