package com.curso.hexagonal.application.dto;

import com.curso.hexagonal.domain.model.OrderItem;
import java.math.BigDecimal;

/**
 * DTO de respuesta para cada artículo de una orden.
 */
public record OrderItemResponse(
    String sku,
    String productName,
    BigDecimal unitPrice,
    String currency,
    int quantity,
    BigDecimal subtotal
) {
    public static OrderItemResponse fromDomain(OrderItem item) {
        return new OrderItemResponse(
            item.getSku().value(),
            item.getProductName(),
            item.getUnitPrice().amount(),
            item.getUnitPrice().currency().getCurrencyCode(),
            item.getQuantity().value(),
            item.subtotal().amount()
        );
    }
}
