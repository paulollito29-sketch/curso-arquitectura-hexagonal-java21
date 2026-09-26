package com.curso.hexagonal.domain.exceptions;

import com.curso.hexagonal.domain.valueobjects.OrderId;

public class OrderNotFoundException extends DomainException {
    public OrderNotFoundException(OrderId orderId) {
        super("ORDER_NOT_FOUND", "No se encontró el pedido con identificador: " + orderId.value());
    }

    public OrderNotFoundException(String message) {
        super("ORDER_NOT_FOUND", message);
    }
}
