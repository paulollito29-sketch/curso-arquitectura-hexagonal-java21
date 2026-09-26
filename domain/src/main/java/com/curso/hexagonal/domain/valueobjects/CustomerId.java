package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import java.util.Objects;
import java.util.UUID;

/**
 * Value Object para identificar un cliente.
 */
public record CustomerId(UUID value) {

    public CustomerId {
        if (value == null) {
            throw new InvalidValueException("El CustomerId no puede ser nulo.");
        }
    }

    public static CustomerId random() {
        return new CustomerId(UUID.randomUUID());
    }

    public static CustomerId of(String rawId) {
        try {
            return new CustomerId(UUID.fromString(Objects.requireNonNull(rawId, "El rawId no puede ser nulo")));
        } catch (IllegalArgumentException ex) {
            throw new InvalidValueException("Formato UUID inválido para CustomerId: " + rawId);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
