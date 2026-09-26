package com.curso.hexagonal.application.ports.in;

import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.dto.ProcessPaymentCommand;

/**
 * Puerto de Entrada para procesar el pago de un pedido existente.
 */
public interface ProcessOrderPaymentUseCase {

    OrderResponse execute(ProcessPaymentCommand command);
}
