package com.curso.hexagonal.application.dto;

import java.util.List;

/**
 * Comando que transporta los datos necesarios para invocar el caso de uso CreateOrderUseCase.
 */
public record CreateOrderCommand(
    String customerId,
    List<OrderItemCommand> items
) {}
