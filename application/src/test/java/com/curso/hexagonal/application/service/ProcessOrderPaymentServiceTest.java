package com.curso.hexagonal.application.service;

import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.dto.PaymentResult;
import com.curso.hexagonal.application.dto.ProcessPaymentCommand;
import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.application.ports.out.PaymentGatewayPort;
import com.curso.hexagonal.domain.events.DomainEvent;
import com.curso.hexagonal.domain.exceptions.OrderNotFoundException;
import com.curso.hexagonal.domain.exceptions.PaymentFailedException;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.model.OrderItem;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcessOrderPaymentServiceTest {

    private InMemoryOrderRepository orderRepository;
    private StubPaymentGateway paymentGateway;
    private SpyEventPublisher eventPublisher;
    private ProcessOrderPaymentService paymentService;

    @BeforeEach
    void setUp() {
        orderRepository = new InMemoryOrderRepository();
        paymentGateway = new StubPaymentGateway();
        eventPublisher = new SpyEventPublisher();
        paymentService = new ProcessOrderPaymentService(orderRepository, paymentGateway, eventPublisher);
    }

    @Test
    @DisplayName("Debe procesar el pago exitosamente y actualizar la orden a PAID con ID de transacción")
    void shouldProcessPaymentSuccessfully() {
        Order order = Order.create(
            OrderId.random(),
            CustomerId.random(),
            List.of(new OrderItem(ProductSku.of("ITEM-1"), "Teclado", Money.usd(80.00), Quantity.of(1)))
        );
        orderRepository.save(order);
        paymentGateway.setNextResult(PaymentResult.success("TX-123456"));

        OrderResponse response = paymentService.execute(new ProcessPaymentCommand(order.getId().toString(), "tok_visa"));

        assertThat(response.statusCode()).isEqualTo("PAID");
        assertThat(response.transactionId()).isEqualTo("TX-123456");
        assertThat(response.paidAt()).isNotNull();

        assertThat(eventPublisher.publishedEvents)
            .filteredOn(e -> e instanceof DomainEvent.OrderPaidEvent)
            .hasSize(1);
    }

    @Test
    @DisplayName("Debe lanzar PaymentFailedException y marcar la orden como FAILED si la pasarela rechaza el cobro")
    void shouldHandleFailedPayment() {
        Order order = Order.create(
            OrderId.random(),
            CustomerId.random(),
            List.of(new OrderItem(ProductSku.of("ITEM-1"), "Teclado", Money.usd(80.00), Quantity.of(1)))
        );
        orderRepository.save(order);
        paymentGateway.setNextResult(PaymentResult.failure("Fondos insuficientes"));

        ProcessPaymentCommand command = new ProcessPaymentCommand(order.getId().toString(), "tok_declined");

        assertThatThrownBy(() -> paymentService.execute(command))
            .isInstanceOf(PaymentFailedException.class)
            .hasMessageContaining("Fondos insuficientes");

        Order updatedOrder = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(updatedOrder.getStatus().code()).isEqualTo("FAILED");

        assertThat(eventPublisher.publishedEvents)
            .filteredOn(e -> e instanceof DomainEvent.OrderFailedEvent)
            .hasSize(1);
    }

    @Test
    @DisplayName("Debe lanzar OrderNotFoundException si el pedido no existe")
    void shouldThrowExceptionWhenOrderNotFound() {
        ProcessPaymentCommand command = new ProcessPaymentCommand(OrderId.random().toString(), "tok_visa");

        assertThatThrownBy(() -> paymentService.execute(command))
            .isInstanceOf(OrderNotFoundException.class);
    }

    static class InMemoryOrderRepository implements OrderRepositoryPort {
        private final Map<OrderId, Order> database = new HashMap<>();

        @Override
        public Order save(Order order) {
            database.put(order.getId(), order);
            return order;
        }

        @Override
        public Optional<Order> findById(OrderId id) {
            return Optional.ofNullable(database.get(id));
        }

        @Override
        public List<Order> findAll() {
            return new ArrayList<>(database.values());
        }
    }

    static class StubPaymentGateway implements PaymentGatewayPort {
        private PaymentResult nextResult = PaymentResult.success("TX-DEFAULT");

        public void setNextResult(PaymentResult nextResult) {
            this.nextResult = nextResult;
        }

        @Override
        public PaymentResult processPayment(OrderId orderId, Money amount, String paymentMethodToken) {
            return nextResult;
        }
    }

    static class SpyEventPublisher implements DomainEventPublisherPort {
        final List<DomainEvent> publishedEvents = new ArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            publishedEvents.add(event);
        }
    }
}
