package com.curso.hexagonal.application.service;

import com.curso.hexagonal.application.dto.CreateOrderCommand;
import com.curso.hexagonal.application.dto.OrderItemCommand;
import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.application.ports.out.InventoryPort;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.domain.events.DomainEvent;
import com.curso.hexagonal.domain.exceptions.InsufficientStockException;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateOrderServiceTest {

    private InMemoryOrderRepository orderRepository;
    private StubInventoryPort inventoryPort;
    private SpyEventPublisher eventPublisher;
    private CreateOrderService createOrderService;

    @BeforeEach
    void setUp() {
        orderRepository = new InMemoryOrderRepository();
        inventoryPort = new StubInventoryPort();
        eventPublisher = new SpyEventPublisher();
        createOrderService = new CreateOrderService(orderRepository, inventoryPort, eventPublisher);
    }

    @Test
    @DisplayName("Debe orquestar la creación de un pedido exitosamente guardando en el repositorio y publicando evento")
    void shouldCreateOrderSuccessfully() {
        UUID customerId = UUID.randomUUID();
        CreateOrderCommand command = new CreateOrderCommand(
            customerId.toString(),
            List.of(
                new OrderItemCommand("SKU-1", "Monitor 4K", BigDecimal.valueOf(350.00), "USD", 1),
                new OrderItemCommand("SKU-2", "Cable HDMI", BigDecimal.valueOf(15.00), "USD", 2)
            )
        );

        OrderResponse response = createOrderService.execute(command);

        assertThat(response.orderId()).isNotNull();
        assertThat(response.customerId()).isEqualTo(customerId.toString());
        assertThat(response.statusCode()).isEqualTo("PENDING_PAYMENT");
        assertThat(response.totalAmount()).isEqualByComparingTo(BigDecimal.valueOf(380.00));
        assertThat(response.items()).hasSize(2);

        // Verificar persistencia en el repositorio en memoria
        OrderId createdId = OrderId.of(response.orderId());
        assertThat(orderRepository.findById(createdId)).isPresent();

        // Verificar publicación de eventos
        assertThat(eventPublisher.publishedEvents).hasSize(1);
        assertThat(eventPublisher.publishedEvents.getFirst()).isInstanceOf(DomainEvent.OrderCreatedEvent.class);
    }

    @Test
    @DisplayName("Debe lanzar InsufficientStockException si el inventario rechaza la reserva")
    void shouldFailWhenStockIsNotAvailable() {
        inventoryPort.setAvailable(false);
        CreateOrderCommand command = new CreateOrderCommand(
            UUID.randomUUID().toString(),
            List.of(new OrderItemCommand("SKU-NO-STOCK", "PlayStation 5", BigDecimal.valueOf(500.00), "USD", 1))
        );

        assertThatThrownBy(() -> createOrderService.execute(command))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("Stock insuficiente");

        assertThat(orderRepository.findAll()).isEmpty();
        assertThat(eventPublisher.publishedEvents).isEmpty();
    }

    // --- Dobles de prueba (Test Doubles / Stubs en memoria) ---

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

    static class StubInventoryPort implements InventoryPort {
        private boolean available = true;

        public void setAvailable(boolean available) {
            this.available = available;
        }

        @Override
        public boolean checkAndReserveStock(ProductSku sku, Quantity quantity) {
            return available;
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
