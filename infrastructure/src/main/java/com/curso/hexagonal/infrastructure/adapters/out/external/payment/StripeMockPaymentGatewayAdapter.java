package com.curso.hexagonal.infrastructure.adapters.out.external.payment;

import com.curso.hexagonal.application.dto.PaymentResult;
import com.curso.hexagonal.application.ports.out.PaymentGatewayPort;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

import java.util.UUID;

/**
 * Adaptador Secundario (Driven Adapter) que conecta con una Pasarela de Pagos externa (ej. Stripe).
 * 
 * Aspectos de Java 21 y Spring Boot 3:
 * 1. Utiliza el cliente HTTP moderno 'RestClient' de Spring Boot 3.
 * 2. Diseñado para ejecutarse sobre Virtual Threads (Project Loom), donde las operaciones
 *    de I/O bloqueantes no consumen hilos del sistema operativo.
 */
public class StripeMockPaymentGatewayAdapter implements PaymentGatewayPort {

    private static final Logger log = LoggerFactory.getLogger(StripeMockPaymentGatewayAdapter.class);
    private final RestClient restClient;

    public StripeMockPaymentGatewayAdapter(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
            .baseUrl("https://api.stripe-mock.local/v1")
            .build();
    }

    @Override
    public PaymentResult processPayment(OrderId orderId, Money amount, String paymentMethodToken) {
        log.info("[VirtualThread: {}] Procesando cobro para OrderId: {} por importe: {} con token: {}",
            Thread.currentThread(), orderId, amount, paymentMethodToken);

        // Simular llamada de red externa (aprovechando Virtual Threads sin bloquear el OS thread)
        try {
            Thread.sleep(150);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentResult.failure("Operación interrumpida durante la llamada a la pasarela.");
        }

        // Reglas de simulación para pruebas del curso:
        if ("tok_declined".equalsIgnoreCase(paymentMethodToken)) {
            log.warn("Cobro rechazado por la pasarela de pagos para el pedido: {}", orderId);
            return PaymentResult.failure("Tarjeta rechazada por fondos insuficientes o sospecha de fraude.");
        }

        if ("tok_error".equalsIgnoreCase(paymentMethodToken)) {
            log.error("Error de conectividad simulado con la pasarela de pagos para el pedido: {}", orderId);
            return PaymentResult.failure("Timeout al comunicarse con el proveedor financiero.");
        }

        String transactionId = "ch_stripe_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        log.info("Cobro autorizado exitosamente. Transacción: {}", transactionId);
        return PaymentResult.success(transactionId);
    }
}
