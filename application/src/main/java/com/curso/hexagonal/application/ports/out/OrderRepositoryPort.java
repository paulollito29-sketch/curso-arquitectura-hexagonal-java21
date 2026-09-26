package com.curso.hexagonal.application.ports.out;

import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de Salida (Driven Port / Secondary Port) para la persistencia de pedidos.
 * Define el contrato que el núcleo de la aplicación requiere del exterior
 * para almacenar y recuperar agregados Order.
 */
public interface OrderRepositoryPort {

    Order save(Order order);

    Optional<Order> findById(OrderId id);

    List<Order> findAll();
}
