package com.curso.hexagonal.domain.model;

import com.curso.hexagonal.domain.events.DomainEvent;
import com.curso.hexagonal.domain.exceptions.InvalidOrderStateException;
import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import com.curso.hexagonal.domain.status.OrderStatus;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    @Test
    @DisplayName("Debe crear un pedido correctamente con estado PENDING_PAYMENT y calcular el total")
    void shouldCreateOrderSuccessfully() {
        OrderId orderId = OrderId.random();
        CustomerId customerId = CustomerId.random();
        List<OrderItem> items = List.of(
            new OrderItem(ProductSku.of("LAPTOP-PRO-16"), "Laptop Pro 16", Money.usd(1500.00), Quantity.of(1)),
            new OrderItem(ProductSku.of("MOUSE-ERG-01"), "Mouse Ergonómico", Money.usd(50.00), Quantity.of(2))
        );

        Order order = Order.create(orderId, customerId, items);

        assertThat(order.getId()).isEqualTo(orderId);
        assertThat(order.getCustomerId()).isEqualTo(customerId);
        assertThat(order.getStatus()).isInstanceOf(OrderStatus.PendingPayment.class);
        assertThat(order.getTotalAmount()).isEqualTo(Money.usd(1600.00));
        assertThat(order.getItems()).hasSize(2);

        List<DomainEvent> events = order.pullDomainEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(DomainEvent.OrderCreatedEvent.class);
    }

    @Test
    @DisplayName("Debe lanzar excepción si se intenta crear un pedido sin artículos")
    void shouldThrowExceptionWhenCreatingOrderWithoutItems() {
        OrderId orderId = OrderId.random();
        CustomerId customerId = CustomerId.random();

        assertThatThrownBy(() -> Order.create(orderId, customerId, List.of()))
            .isInstanceOf(InvalidValueException.class)
            .hasMessageContaining("al menos un artículo");
    }

    @Test
    @DisplayName("Debe transicionar a PAID y emitir OrderPaidEvent al pagar")
    void shouldTransitionToPaidSuccessfully() {
        Order order = Order.create(
            OrderId.random(),
            CustomerId.random(),
            List.of(new OrderItem(ProductSku.of("KEY-01"), "Teclado Mecánico", Money.usd(100.00), Quantity.of(1)))
        );
        order.pullDomainEvents(); // Limpiar eventos de creación

        order.markAsPaid("TX-STRIPE-998877");

        assertThat(order.getStatus()).isInstanceOf(OrderStatus.Paid.class);
        OrderStatus.Paid paidStatus = (OrderStatus.Paid) order.getStatus();
        assertThat(paidStatus.transactionId()).isEqualTo("TX-STRIPE-998877");
        assertThat(paidStatus.paidAt()).isNotNull();

        List<DomainEvent> events = order.pullDomainEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(DomainEvent.OrderPaidEvent.class);
    }

    @Test
    @DisplayName("Debe fallar al intentar pagar un pedido que ya estaba pagado")
    void shouldFailWhenPayingAnAlreadyPaidOrder() {
        Order order = Order.create(
            OrderId.random(),
            CustomerId.random(),
            List.of(new OrderItem(ProductSku.of("KEY-01"), "Teclado", Money.usd(100.00), Quantity.of(1)))
        );
        order.markAsPaid("TX-1");

        assertThatThrownBy(() -> order.markAsPaid("TX-2"))
            .isInstanceOf(InvalidOrderStateException.class)
            .hasMessageContaining("ya fue pagado");
    }

    @Test
    @DisplayName("Debe fallar al intentar cancelar un pedido que ya está pagado")
    void shouldFailWhenCancellingPaidOrder() {
        Order order = Order.create(
            OrderId.random(),
            CustomerId.random(),
            List.of(new OrderItem(ProductSku.of("KEY-01"), "Teclado", Money.usd(100.00), Quantity.of(1)))
        );
        order.markAsPaid("TX-1");

        assertThatThrownBy(() -> order.cancel("Cliente se arrepintió"))
            .isInstanceOf(InvalidOrderStateException.class)
            .hasMessageContaining("ya ha sido pagado");
    }

    @Test
    @DisplayName("Debe cancelar un pedido pendiente y emitir OrderCancelledEvent")
    void shouldCancelPendingOrder() {
        Order order = Order.create(
            OrderId.random(),
            CustomerId.random(),
            List.of(new OrderItem(ProductSku.of("KEY-01"), "Teclado", Money.usd(100.00), Quantity.of(1)))
        );
        order.pullDomainEvents();

        order.cancel("Error en la orden de compra");

        assertThat(order.getStatus()).isInstanceOf(OrderStatus.Cancelled.class);
        OrderStatus.Cancelled cancelled = (OrderStatus.Cancelled) order.getStatus();
        assertThat(cancelled.reason()).isEqualTo("Error en la orden de compra");

        List<DomainEvent> events = order.pullDomainEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(DomainEvent.OrderCancelledEvent.class);
    }
}
