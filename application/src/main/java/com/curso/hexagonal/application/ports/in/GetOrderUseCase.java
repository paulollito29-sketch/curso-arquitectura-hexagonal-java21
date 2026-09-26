package com.curso.hexagonal.application.ports.in;

import com.curso.hexagonal.application.dto.OrderResponse;
import java.util.List;

/**
 * Puerto de Entrada para consultas de pedidos.
 */
public interface GetOrderUseCase {

    OrderResponse execute(String orderId);

    List<OrderResponse> executeListAll();
}
