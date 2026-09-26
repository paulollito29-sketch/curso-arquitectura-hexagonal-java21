package com.curso.hexagonal.application.dto;

import java.math.BigDecimal;

/**
 * Comando que representa una línea de artículo solicitada para un nuevo pedido.
 */
public record OrderItemCommand(
    String sku,
    String productName,
    BigDecimal unitPrice,
    String currency,
    int quantity
) {}
