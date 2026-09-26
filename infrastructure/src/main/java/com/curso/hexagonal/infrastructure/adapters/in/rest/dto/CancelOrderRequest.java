package com.curso.hexagonal.infrastructure.adapters.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO para la cancelación de un pedido.
 */
public record CancelOrderRequest(
    @NotBlank(message = "El motivo de la cancelación es obligatorio")
    String reason
) {}
