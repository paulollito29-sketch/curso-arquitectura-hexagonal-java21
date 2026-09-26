package com.curso.hexagonal.infrastructure.adapters.in.rest.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * DTO de solicitud HTTP para una línea de pedido.
 * Utiliza validación declarativa de Jakarta (Bean Validation).
 */
public record OrderItemRequest(
    @NotBlank(message = "El SKU del producto es obligatorio")
    String sku,

    @NotBlank(message = "El nombre del producto es obligatorio")
    String productName,

    @NotNull(message = "El precio unitario es obligatorio")
    @DecimalMin(value = "0.01", message = "El precio unitario debe ser al menos 0.01")
    BigDecimal unitPrice,

    @NotBlank(message = "La divisa es obligatoria (ej: USD, EUR)")
    String currency,

    @Min(value = 1, message = "La cantidad mínima por artículo es 1")
    int quantity
) {}
