package com.curso.hexagonal.application.service;

import com.curso.hexagonal.application.dto.CreateOrderCommand;
import com.curso.hexagonal.application.dto.OrderItemCommand;
import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.ports.in.CreateOrderUseCase;
import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.application.ports.out.InventoryPort;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.domain.exceptions.InsufficientStockException;
import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.model.OrderItem;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Servicio de Aplicación que implementa el caso de uso CreateOrderUseCase.
 * 
 * Principios de Arquitectura Hexagonal:
 * 1. Es un POJO de Java 21 puro (sin anotaciones de Spring como @Service o @Transactional).
 * 2. Orquesta la interacción entre el modelo de dominio y los puertos de salida (Driven Ports).
 * 3. Garantiza que las reglas de negocio permanezcan en el Agregado Order y no se dispersen aquí.
 */
public class CreateOrderService implements CreateOrderUseCase {

    private final OrderRepositoryPort orderRepository;
    private final InventoryPort inventoryPort;
    private final DomainEventPublisherPort eventPublisher;

    public CreateOrderService(
        OrderRepositoryPort orderRepository,
        InventoryPort inventoryPort,
        DomainEventPublisherPort eventPublisher
    ) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository no puede ser nulo");
        this.inventoryPort = Objects.requireNonNull(inventoryPort, "inventoryPort no puede ser nulo");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher no puede ser nulo");
    }

    @Override
    public OrderResponse execute(CreateOrderCommand command) {
        Objects.requireNonNull(command, "El comando CreateOrderCommand no puede ser nulo");
        if (command.items() == null || command.items().isEmpty()) {
            throw new InvalidValueException("El pedido debe contener al menos un artículo");
        }

        CustomerId customerId = CustomerId.of(command.customerId());
        List<OrderItem> domainItems = new ArrayList<>();

        // Validar disponibilidad en inventario y construir items
        for (OrderItemCommand itemCmd : command.items()) {
            ProductSku sku = ProductSku.of(itemCmd.sku());
            Quantity quantity = Quantity.of(itemCmd.quantity());
            Money unitPrice = Money.of(itemCmd.unitPrice(), java.util.Currency.getInstance(itemCmd.currency()));

            boolean hasStock = inventoryPort.checkAndReserveStock(sku, quantity);
            if (!hasStock) {
                throw new InsufficientStockException(sku, quantity.value(), 0);
            }

            domainItems.add(new OrderItem(sku, itemCmd.productName(), unitPrice, quantity));
        }

        // Crear la entidad raíz de agregado ejecutando invariantes de negocio
        OrderId orderId = OrderId.random();
        Order order = Order.create(orderId, customerId, domainItems);

        // Persistir mediante el puerto de salida
        Order savedOrder = orderRepository.save(order);

        // Despachar eventos de dominio acumulados
        eventPublisher.publishAll(order.pullDomainEvents());

        return OrderResponse.fromDomain(savedOrder);
    }
}
