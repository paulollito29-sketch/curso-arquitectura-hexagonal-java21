package com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Repositorio de Spring Data JPA.
 * Solo maneja tipos de persistencia JPA y reside en la capa de infraestructura.
 */
@Repository
public interface SpringDataOrderJpaRepository extends JpaRepository<OrderJpaEntity, UUID> {
}
