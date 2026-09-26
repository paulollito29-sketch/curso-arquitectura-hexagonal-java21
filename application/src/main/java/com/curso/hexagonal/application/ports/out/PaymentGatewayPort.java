package com.curso.hexagonal.application.ports.out;

import com.curso.hexagonal.application.dto.PaymentResult;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;

/**
 * Puerto de Salida para delegar cobros monetarios a pasarelas de pago externas (e.g. Stripe, PayPal).
 */
public interface PaymentGatewayPort {

    PaymentResult processPayment(OrderId orderId, Money amount, String paymentMethodToken);
}
