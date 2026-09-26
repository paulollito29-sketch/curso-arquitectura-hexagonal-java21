package com.curso.hexagonal.infrastructure.adapters.in.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * DTO de solicitud HTTP para crear una orden.
 */
public record CreateOrderRequest(
    @NotBlank(message = "El ID del cliente (customerId) es obligatorio")
    String customerId,

    @NotEmpty(message = "La orden debe contener al menos un artículo")
    @Valid
    List<OrderItemRequest> items
) {}
