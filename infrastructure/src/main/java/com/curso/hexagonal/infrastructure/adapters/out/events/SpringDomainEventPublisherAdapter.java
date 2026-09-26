package com.curso.hexagonal.infrastructure.adapters.out.events;

import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.domain.events.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

/**
 * Adaptador Secundario (Driven Adapter) para la publicación de eventos de dominio.
 * Utiliza ApplicationEventPublisher de Spring para distribuir eventos internamente
 * sin que las capas centrales de dominio y aplicación conozcan este mecanismo.
 */
public class SpringDomainEventPublisherAdapter implements DomainEventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(SpringDomainEventPublisherAdapter.class);
    private final ApplicationEventPublisher eventPublisher;

    public SpringDomainEventPublisherAdapter(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher no puede ser nulo");
    }

    @Override
    public void publish(DomainEvent event) {
        log.info("📢 [Evento de Dominio Publicado]: {} (Ocurrido en: {})", event, event.occurredOn());
        eventPublisher.publishEvent(event);
    }
}
