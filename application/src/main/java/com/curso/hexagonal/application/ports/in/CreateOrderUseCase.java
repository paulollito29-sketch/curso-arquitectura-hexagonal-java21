package com.curso.hexagonal.application.ports.in;

import com.curso.hexagonal.application.dto.CreateOrderCommand;
import com.curso.hexagonal.application.dto.OrderResponse;

/**
 * Puerto de Entrada (Driving Port / Inbound Port) para la creación de un nuevo pedido.
 * Representa el caso de uso expuesto a los adaptadores primarios (e.g. REST Controller).
 */
public interface CreateOrderUseCase {

    OrderResponse execute(CreateOrderCommand command);
}
