package com.curso.hexagonal.infrastructure.adapters.out.persistence.inmemory;

import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador Secundario (Driven Adapter) de Persistencia en Memoria.
 * 
 * En Arquitectura Hexagonal, tener un adaptador en memoria permite:
 * 1. Probar y ejecutar toda la aplicación de inmediato sin depender de Docker ni PostgreSQL.
 * 2. Desarrollar nuevas características con ciclo de feedback en milisegundos.
 * 3. Demostrar la intercambiabilidad de adaptadores sin alterar una sola línea de lógica de negocio.
 */
public class InMemoryOrderRepositoryAdapter implements OrderRepositoryPort {

    private final Map<OrderId, Order> storage = new ConcurrentHashMap<>();

    @Override
    public Order save(Order order) {
        storage.put(order.getId(), order);
        return order;
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Order> findAll() {
        return new ArrayList<>(storage.values());
    }

    public void clear() {
        storage.clear();
    }
}
