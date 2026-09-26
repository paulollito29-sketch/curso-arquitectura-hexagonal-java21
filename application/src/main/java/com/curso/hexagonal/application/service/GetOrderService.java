package com.curso.hexagonal.application.service;

import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.ports.in.GetOrderUseCase;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.domain.exceptions.OrderNotFoundException;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.util.List;
import java.util.Objects;

/**
 * Servicio de Aplicación para consultas de pedidos.
 */
public class GetOrderService implements GetOrderUseCase {

    private final OrderRepositoryPort orderRepository;

    public GetOrderService(OrderRepositoryPort orderRepository) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository no puede ser nulo");
    }

    @Override
    public OrderResponse execute(String rawOrderId) {
        OrderId orderId = OrderId.of(rawOrderId);
        return orderRepository.findById(orderId)
            .map(OrderResponse::fromDomain)
            .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    @Override
    public List<OrderResponse> executeListAll() {
        return orderRepository.findAll().stream()
            .map(OrderResponse::fromDomain)
            .toList();
    }
}
