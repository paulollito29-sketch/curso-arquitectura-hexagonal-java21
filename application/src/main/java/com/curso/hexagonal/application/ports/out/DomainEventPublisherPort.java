package com.curso.hexagonal.application.ports.out;

import com.curso.hexagonal.domain.events.DomainEvent;
import java.util.List;

/**
 * Puerto de Salida para la publicación desacoplada de eventos de dominio.
 * Permite que los adaptadores secundarios difundan eventos hacia Spring ApplicationEvents,
 * un message broker (Kafka, RabbitMQ) o logs de auditoría.
 */
public interface DomainEventPublisherPort {

    void publish(DomainEvent event);

    default void publishAll(List<DomainEvent> events) {
        if (events != null) {
            events.forEach(this::publish);
        }
    }
}
