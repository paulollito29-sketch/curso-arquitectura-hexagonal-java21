package com.curso.hexagonal.application.dto;

import java.util.Objects;

/**
 * Resultado de una operación de cobro procesada por una pasarela de pagos.
 */
public record PaymentResult(
    boolean successful,
    String transactionId,
    String errorMessage
) {
    public static PaymentResult success(String transactionId) {
        return new PaymentResult(true, Objects.requireNonNull(transactionId), null);
    }

    public static PaymentResult failure(String errorMessage) {
        return new PaymentResult(false, null, Objects.requireNonNull(errorMessage));
    }
}
