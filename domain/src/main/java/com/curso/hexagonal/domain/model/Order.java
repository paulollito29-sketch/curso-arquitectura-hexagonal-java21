package com.curso.hexagonal.domain.model;

import com.curso.hexagonal.domain.events.DomainEvent;
import com.curso.hexagonal.domain.exceptions.InvalidOrderStateException;
import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import com.curso.hexagonal.domain.status.OrderStatus;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Raíz del Agregado (Aggregate Root) del Pedido.
 * 
 * Reglas de Arquitectura Hexagonal y DDD:
 * 1. Encapsula todas las invariantes y reglas de negocio del ciclo de vida del pedido.
 * 2. Cero anotaciones de JPA (@Entity, @Table, @Column).
 * 3. Utiliza Pattern Matching de Java 21 para transiciones de estado seguras y exhaustivas.
 * 4. Gestiona y expone eventos de dominio ('pullDomainEvents').
 */
public class Order {

    private final OrderId id;
    private final CustomerId customerId;
    private OrderStatus status;
    private final List<OrderItem> items;
    private final Money totalAmount;
    private final Instant createdAt;
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    private Order(OrderId id, CustomerId customerId, OrderStatus status, List<OrderItem> items, Money totalAmount, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "El ID de la orden no puede ser nulo");
        this.customerId = Objects.requireNonNull(customerId, "El ID del cliente no puede ser nulo");
        this.status = Objects.requireNonNull(status, "El estado no puede ser nulo");
        this.items = List.copyOf(Objects.requireNonNull(items, "Los items no pueden ser nulos"));
        this.totalAmount = Objects.requireNonNull(totalAmount, "El total no puede ser nulo");
        this.createdAt = Objects.requireNonNull(createdAt, "La fecha de creación no puede ser nula");
    }

    /**
     * Factory method para crear un nuevo Pedido asegurando las invariantes iniciales.
     */
    public static Order create(OrderId id, CustomerId customerId, List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            throw new InvalidValueException("Un pedido debe contener al menos un artículo (OrderItem).");
        }

        Money total = calculateTotal(items);
        Instant now = Instant.now();
        OrderStatus initialStatus = new OrderStatus.PendingPayment();

        Order order = new Order(id, customerId, initialStatus, items, total, now);
        order.recordEvent(new DomainEvent.OrderCreatedEvent(id, customerId, total, now));
        return order;
    }

    /**
     * Reconstituye el agregado desde la persistencia sin disparar eventos de dominio.
     */
    public static Order reconstitute(OrderId id, CustomerId customerId, OrderStatus status, List<OrderItem> items, Money totalAmount, Instant createdAt) {
        return new Order(id, customerId, status, items, totalAmount, createdAt);
    }

    private static Money calculateTotal(List<OrderItem> items) {
        Money accumulator = Money.zero(items.getFirst().getUnitPrice().currency());
        for (OrderItem item : items) {
            accumulator = accumulator.add(item.subtotal());
        }
        return accumulator;
    }

    /**
     * Transición de negocio: Marcar pedido como pagado.
     * Utiliza pattern matching para verificar el estado actual.
     */
    public void markAsPaid(String transactionId) {
        if (transactionId == null || transactionId.isBlank()) {
            throw new InvalidValueException("El ID de transacción de pago no puede estar vacío");
        }

        switch (this.status) {
            case OrderStatus.PendingPayment ignored -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Paid(now, transactionId);
                recordEvent(new DomainEvent.OrderPaidEvent(this.id, transactionId, this.totalAmount, now));
            }
            case OrderStatus.Paid p -> 
                throw new InvalidOrderStateException("El pedido ya fue pagado con anterioridad en: " + p.paidAt());
            case OrderStatus.Cancelled c -> 
                throw new InvalidOrderStateException("No se puede pagar un pedido cancelado. Motivo: " + c.reason());
            case OrderStatus.Failed f -> 
                throw new InvalidOrderStateException("No se puede pagar un pedido fallido. Motivo: " + f.reason());
            case OrderStatus.Draft ignored -> 
                throw new InvalidOrderStateException("No se puede pagar un pedido en borrador.");
        }
    }

    /**
     * Transición de negocio: Cancelar pedido.
     */
    public void cancel(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new InvalidValueException("El motivo de cancelación no puede estar vacío.");
        }

        switch (this.status) {
            case OrderStatus.Paid p -> 
                throw new InvalidOrderStateException("No se puede cancelar directamente un pedido que ya ha sido pagado.");
            case OrderStatus.Cancelled c -> 
                throw new InvalidOrderStateException("El pedido ya se encuentra cancelado.");
            case OrderStatus.Draft d -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Cancelled(now, reason);
                recordEvent(new DomainEvent.OrderCancelledEvent(this.id, reason, now));
            }
            case OrderStatus.PendingPayment pp -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Cancelled(now, reason);
                recordEvent(new DomainEvent.OrderCancelledEvent(this.id, reason, now));
            }
            case OrderStatus.Failed f -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Cancelled(now, reason);
                recordEvent(new DomainEvent.OrderCancelledEvent(this.id, reason, now));
            }
        }
    }

    /**
     * Transición de negocio: Marcar pedido como fallido (por ejemplo, rechazo definitivo de pago).
     */
    public void markAsFailed(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new InvalidValueException("El motivo de fallo no puede estar vacío.");
        }

        switch (this.status) {
            case OrderStatus.Paid p -> 
                throw new InvalidOrderStateException("No se puede marcar como fallido un pedido ya pagado.");
            case OrderStatus.Cancelled c -> 
                throw new InvalidOrderStateException("El pedido ya está cancelado.");
            case OrderStatus.Draft d -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Failed(now, reason);
                recordEvent(new DomainEvent.OrderFailedEvent(this.id, reason, now));
            }
            case OrderStatus.PendingPayment pp -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Failed(now, reason);
                recordEvent(new DomainEvent.OrderFailedEvent(this.id, reason, now));
            }
            case OrderStatus.Failed f -> {
                Instant now = Instant.now();
                this.status = new OrderStatus.Failed(now, reason);
                recordEvent(new DomainEvent.OrderFailedEvent(this.id, reason, now));
            }
        }
    }

    private void recordEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    /**
     * Extrae los eventos de dominio acumulados y limpia la lista interna.
     */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = List.copyOf(this.domainEvents);
        this.domainEvents.clear();
        return events;
    }

    public OrderId getId() {
        return id;
    }

    public CustomerId getCustomerId() {
        return customerId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public Money getTotalAmount() {
        return totalAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Order order)) return false;
        return Objects.equals(id, order.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
