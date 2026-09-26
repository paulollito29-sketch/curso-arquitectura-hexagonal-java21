package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import java.util.Objects;
import java.util.UUID;

/**
 * Identificador único e inmutable para la Entidad Raíz de Agregado Order.
 * Implementado como un record de Java 21 con validación en el constructor compacto.
 */
public record OrderId(UUID value) {

    public OrderId {
        if (value == null) {
            throw new InvalidValueException("El identificador del pedido (OrderId) no puede ser nulo.");
        }
    }

    public static OrderId random() {
        return new OrderId(UUID.randomUUID());
    }

    public static OrderId of(String rawId) {
        try {
            return new OrderId(UUID.fromString(Objects.requireNonNull(rawId, "El ID no puede ser nulo")));
        } catch (IllegalArgumentException ex) {
            throw new InvalidValueException("El formato del UUID de OrderId es inválido: " + rawId);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
