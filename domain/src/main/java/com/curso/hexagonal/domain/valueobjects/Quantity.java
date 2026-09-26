package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;

/**
 * Value Object para representar cantidades de productos en el pedido.
 */
public record Quantity(int value) {

    public Quantity {
        if (value <= 0) {
            throw new InvalidValueException("La cantidad debe ser estrictamente mayor que cero. Valor recibido: " + value);
        }
    }

    public static Quantity of(int value) {
        return new Quantity(value);
    }
}
