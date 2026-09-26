package com.curso.hexagonal.domain.events;

import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.time.Instant;

/**
 * Contrato base para todos los Eventos de Dominio.
 * Modelado como 'sealed interface' de Java 21 para permitir procesamiento exhaustivo
 * mediante pattern matching en los publicadores y escuchadores de eventos.
 */
public sealed interface DomainEvent permits 
    DomainEvent.OrderCreatedEvent,
    DomainEvent.OrderPaidEvent,
    DomainEvent.OrderCancelledEvent,
    DomainEvent.OrderFailedEvent {

    Instant occurredOn();
    OrderId orderId();

    record OrderCreatedEvent(
        OrderId orderId,
        CustomerId customerId,
        Money totalAmount,
        Instant occurredOn
    ) implements DomainEvent {}

    record OrderPaidEvent(
        OrderId orderId,
        String transactionId,
        Money totalAmount,
        Instant occurredOn
    ) implements DomainEvent {}

    record OrderCancelledEvent(
        OrderId orderId,
        String reason,
        Instant occurredOn
    ) implements DomainEvent {}

    record OrderFailedEvent(
        OrderId orderId,
        String reason,
        Instant occurredOn
    ) implements DomainEvent {}
}
