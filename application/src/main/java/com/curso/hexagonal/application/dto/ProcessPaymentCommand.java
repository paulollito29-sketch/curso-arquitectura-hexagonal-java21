package com.curso.hexagonal.application.dto;

/**
 * Comando para iniciar el procesamiento de cobro de un pedido existente.
 */
public record ProcessPaymentCommand(
    String orderId,
    String paymentMethodToken
) {}
