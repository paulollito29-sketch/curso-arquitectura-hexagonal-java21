package com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa;

import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Adaptador Secundario (Driven Adapter) que implementa el puerto OrderRepositoryPort
 * utilizando Spring Data JPA y una base de datos relacional (PostgreSQL / H2).
 */
public class JpaOrderRepositoryAdapter implements OrderRepositoryPort {

    private final SpringDataOrderJpaRepository jpaRepository;
    private final OrderEntityMapper mapper;

    public JpaOrderRepositoryAdapter(SpringDataOrderJpaRepository jpaRepository, OrderEntityMapper mapper) {
        this.jpaRepository = Objects.requireNonNull(jpaRepository);
        this.mapper = Objects.requireNonNull(mapper);
    }

    @Override
    @Transactional
    public Order save(Order order) {
        OrderJpaEntity entity = mapper.toJpaEntity(order);
        OrderJpaEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(OrderId id) {
        return jpaRepository.findById(id.value())
            .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return jpaRepository.findAll().stream()
            .map(mapper::toDomain)
            .toList();
    }
}
