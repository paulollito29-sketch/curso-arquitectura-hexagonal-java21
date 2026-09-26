package com.curso.hexagonal.infrastructure.adapters.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO para la solicitud de pago de un pedido existente.
 */
public record ProcessPaymentRequest(
    @NotBlank(message = "El token del método de pago (paymentMethodToken) es obligatorio")
    String paymentMethodToken
) {}
