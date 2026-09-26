package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;

/**
 * Value Object para el código único de producto (SKU).
 */
public record ProductSku(String value) {

    public ProductSku {
        if (value == null || value.trim().length() < 3) {
            throw new InvalidValueException("El SKU del producto debe contener al menos 3 caracteres.");
        }
        value = value.trim().toUpperCase();
    }

    public static ProductSku of(String sku) {
        return new ProductSku(sku);
    }

    @Override
    public String toString() {
        return value;
    }
}
