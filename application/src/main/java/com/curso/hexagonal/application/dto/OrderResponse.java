package com.curso.hexagonal.application.dto;

import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.status.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * DTO inmutable de respuesta de la Capa de Aplicación.
 * Emplea pattern matching de Java 21 para extraer la información contextual del estado
 * sin acoplar la capa externa a las clases internas del agregado.
 */
public record OrderResponse(
    String orderId,
    String customerId,
    String statusCode,
    BigDecimal totalAmount,
    String currency,
    Instant createdAt,
    String transactionId,
    Instant paidAt,
    Instant cancelledAt,
    String reason,
    List<OrderItemResponse> items
) {
    public static OrderResponse fromDomain(Order order) {
        String transactionId = null;
        Instant paidAt = null;
        Instant cancelledAt = null;
        String reason = null;

        // Pattern matching de Java 21 para extraer datos de estados específicos
        switch (order.getStatus()) {
            case OrderStatus.Paid p -> {
                transactionId = p.transactionId();
                paidAt = p.paidAt();
            }
            case OrderStatus.Cancelled c -> {
                cancelledAt = c.cancelledAt();
                reason = c.reason();
            }
            case OrderStatus.Failed f -> {
                cancelledAt = f.failedAt();
                reason = f.reason();
            }
            case OrderStatus.Draft d -> {}
            case OrderStatus.PendingPayment pp -> {}
        }

        List<OrderItemResponse> items = order.getItems().stream()
            .map(OrderItemResponse::fromDomain)
            .toList();

        return new OrderResponse(
            order.getId().toString(),
            order.getCustomerId().toString(),
            order.getStatus().code(),
            order.getTotalAmount().amount(),
            order.getTotalAmount().currency().getCurrencyCode(),
            order.getCreatedAt(),
            transactionId,
            paidAt,
            cancelledAt,
            reason,
            items
        );
    }
}
