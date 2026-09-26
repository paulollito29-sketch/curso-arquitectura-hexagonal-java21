package com.curso.hexagonal.domain.exceptions;

import com.curso.hexagonal.domain.valueobjects.OrderId;

public class PaymentFailedException extends DomainException {
    public PaymentFailedException(OrderId orderId, String gatewayReason) {
        super("PAYMENT_FAILED", String.format(
            "El pago para el pedido '%s' fue rechazado. Causa: %s",
            orderId.value(), gatewayReason
        ));
    }
}
