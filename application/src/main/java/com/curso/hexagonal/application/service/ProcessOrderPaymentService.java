package com.curso.hexagonal.application.service;

import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.dto.PaymentResult;
import com.curso.hexagonal.application.dto.ProcessPaymentCommand;
import com.curso.hexagonal.application.ports.in.ProcessOrderPaymentUseCase;
import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.application.ports.out.PaymentGatewayPort;
import com.curso.hexagonal.domain.exceptions.OrderNotFoundException;
import com.curso.hexagonal.domain.exceptions.PaymentFailedException;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.util.Objects;

/**
 * Servicio de Aplicación para orquestar el cobro de una orden.
 */
public class ProcessOrderPaymentService implements ProcessOrderPaymentUseCase {

    private final OrderRepositoryPort orderRepository;
    private final PaymentGatewayPort paymentGatewayPort;
    private final DomainEventPublisherPort eventPublisher;

    public ProcessOrderPaymentService(
        OrderRepositoryPort orderRepository,
        PaymentGatewayPort paymentGatewayPort,
        DomainEventPublisherPort eventPublisher
    ) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository no puede ser nulo");
        this.paymentGatewayPort = Objects.requireNonNull(paymentGatewayPort, "paymentGatewayPort no puede ser nulo");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher no puede ser nulo");
    }

    @Override
    public OrderResponse execute(ProcessPaymentCommand command) {
        Objects.requireNonNull(command, "El comando ProcessPaymentCommand no puede ser nulo");
        OrderId orderId = OrderId.of(command.orderId());

        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new OrderNotFoundException(orderId));

        PaymentResult paymentResult = paymentGatewayPort.processPayment(
            order.getId(),
            order.getTotalAmount(),
            command.paymentMethodToken()
        );

        if (paymentResult.successful()) {
            order.markAsPaid(paymentResult.transactionId());
        } else {
            order.markAsFailed(paymentResult.errorMessage());
        }

        Order savedOrder = orderRepository.save(order);
        eventPublisher.publishAll(order.pullDomainEvents());

        if (!paymentResult.successful()) {
            throw new PaymentFailedException(order.getId(), paymentResult.errorMessage());
        }

        return OrderResponse.fromDomain(savedOrder);
    }
}
