package com.curso.hexagonal.domain.exceptions;

import com.curso.hexagonal.domain.valueobjects.ProductSku;

public class InsufficientStockException extends DomainException {
    public InsufficientStockException(ProductSku sku, int requested, int available) {
        super("INSUFFICIENT_STOCK", String.format(
            "Stock insuficiente para el producto '%s'. Solicitado: %d, Disponible: %d",
            sku.value(), requested, available
        ));
    }
}
