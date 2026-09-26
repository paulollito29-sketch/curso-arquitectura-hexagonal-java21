package com.curso.hexagonal.domain.model;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import java.util.Objects;

/**
 * Entidad interna del Agregado Order que modela una línea de pedido.
 * El ciclo de vida de OrderItem depende exclusivamente de su Order contenedor.
 */
public class OrderItem {

    private final ProductSku sku;
    private final String productName;
    private final Money unitPrice;
    private final Quantity quantity;

    public OrderItem(ProductSku sku, String productName, Money unitPrice, Quantity quantity) {
        this.sku = Objects.requireNonNull(sku, "El SKU no puede ser nulo");
        if (productName == null || productName.isBlank()) {
            throw new InvalidValueException("El nombre del producto no puede estar vacío");
        }
        this.productName = productName.trim();
        this.unitPrice = Objects.requireNonNull(unitPrice, "El precio unitario no puede ser nulo");
        this.quantity = Objects.requireNonNull(quantity, "La cantidad no puede ser nula");
    }

    public ProductSku getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public Quantity getQuantity() {
        return quantity;
    }

    public Money subtotal() {
        return unitPrice.multiply(quantity.value());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderItem item)) return false;
        return Objects.equals(sku, item.sku);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(sku);
    }
}
