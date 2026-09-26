package com.curso.hexagonal.application.ports.in;

import com.curso.hexagonal.application.dto.OrderResponse;

/**
 * Puerto de Entrada para cancelación de pedidos.
 */
public interface CancelOrderUseCase {

    OrderResponse execute(String orderId, String reason);
}
