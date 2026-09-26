package com.curso.hexagonal.application.service;

import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.ports.in.CancelOrderUseCase;
import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.domain.exceptions.OrderNotFoundException;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.util.Objects;

/**
 * Servicio de Aplicación para cancelación de pedidos.
 */
public class CancelOrderService implements CancelOrderUseCase {

    private final OrderRepositoryPort orderRepository;
    private final DomainEventPublisherPort eventPublisher;

    public CancelOrderService(OrderRepositoryPort orderRepository, DomainEventPublisherPort eventPublisher) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository no puede ser nulo");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher no puede ser nulo");
    }

    @Override
    public OrderResponse execute(String rawOrderId, String reason) {
        OrderId orderId = OrderId.of(rawOrderId);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new OrderNotFoundException(orderId));

        order.cancel(reason);

        Order savedOrder = orderRepository.save(order);
        eventPublisher.publishAll(order.pullDomainEvents());

        return OrderResponse.fromDomain(savedOrder);
    }
}
