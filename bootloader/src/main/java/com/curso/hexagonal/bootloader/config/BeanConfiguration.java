package com.curso.hexagonal.bootloader.config;

import com.curso.hexagonal.application.ports.in.CancelOrderUseCase;
import com.curso.hexagonal.application.ports.in.CreateOrderUseCase;
import com.curso.hexagonal.application.ports.in.GetOrderUseCase;
import com.curso.hexagonal.application.ports.in.ProcessOrderPaymentUseCase;
import com.curso.hexagonal.application.ports.out.DomainEventPublisherPort;
import com.curso.hexagonal.application.ports.out.InventoryPort;
import com.curso.hexagonal.application.ports.out.OrderRepositoryPort;
import com.curso.hexagonal.application.ports.out.PaymentGatewayPort;
import com.curso.hexagonal.application.service.CancelOrderService;
import com.curso.hexagonal.application.service.CreateOrderService;
import com.curso.hexagonal.application.service.GetOrderService;
import com.curso.hexagonal.application.service.ProcessOrderPaymentService;
import com.curso.hexagonal.infrastructure.adapters.out.events.SpringDomainEventPublisherAdapter;
import com.curso.hexagonal.infrastructure.adapters.out.external.inventory.MockInventoryAdapter;
import com.curso.hexagonal.infrastructure.adapters.out.external.payment.StripeMockPaymentGatewayAdapter;
import com.curso.hexagonal.infrastructure.adapters.out.persistence.inmemory.InMemoryOrderRepositoryAdapter;
import com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa.JpaOrderRepositoryAdapter;
import com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa.OrderEntityMapper;
import com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa.SpringDataOrderJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.client.RestClient;

/**
 * Configuración central de Inversión de Control (IoC) y Cableado de Dependencias.
 * 
 * Lección Clave de Arquitectura Hexagonal:
 * Los Casos de Uso (CreateOrderService, ProcessOrderPaymentService, etc.) se mantienen
 * como clases Java puras sin anotaciones de Spring (@Service, @Component).
 * Spring las registra e inyecta aquí, en el Bootloader, preservando el desacoplamiento.
 */
@Configuration
public class BeanConfiguration {

    // --- Adaptadores Secundarios (Outbound / Driven) ---

    @Bean
    @ConditionalOnMissingBean(InventoryPort.class)
    public InventoryPort inventoryPort() {
        return new MockInventoryAdapter();
    }

    @Bean
    @ConditionalOnMissingBean(PaymentGatewayPort.class)
    public PaymentGatewayPort paymentGatewayPort(RestClient.Builder restClientBuilder) {
        return new StripeMockPaymentGatewayAdapter(restClientBuilder);
    }

    @Bean
    @ConditionalOnMissingBean(DomainEventPublisherPort.class)
    public DomainEventPublisherPort domainEventPublisherPort(ApplicationEventPublisher publisher) {
        return new SpringDomainEventPublisherAdapter(publisher);
    }

    /**
     * En perfil 'dev' o pruebas locales rápidas: utiliza el repositorio InMemory.
     */
    @Bean
    @Profile("!prod")
    public OrderRepositoryPort inMemoryOrderRepository() {
        return new InMemoryOrderRepositoryAdapter();
    }

    /**
     * En perfil 'prod': utiliza el adaptador de persistencia relacional Spring Data JPA.
     */
    @Bean
    @Profile("prod")
    public OrderRepositoryPort jpaOrderRepository(
        SpringDataOrderJpaRepository jpaRepository,
        OrderEntityMapper mapper
    ) {
        return new JpaOrderRepositoryAdapter(jpaRepository, mapper);
    }

    // --- Casos de Uso (Inbound / Driving Ports) ---

    @Bean
    public CreateOrderUseCase createOrderUseCase(
        OrderRepositoryPort orderRepository,
        InventoryPort inventoryPort,
        DomainEventPublisherPort eventPublisher
    ) {
        return new CreateOrderService(orderRepository, inventoryPort, eventPublisher);
    }

    @Bean
    public ProcessOrderPaymentUseCase processPaymentUseCase(
        OrderRepositoryPort orderRepository,
        PaymentGatewayPort paymentGatewayPort,
        DomainEventPublisherPort eventPublisher
    ) {
        return new ProcessOrderPaymentService(orderRepository, paymentGatewayPort, eventPublisher);
    }

    @Bean
    public GetOrderUseCase getOrderUseCase(OrderRepositoryPort orderRepository) {
        return new GetOrderService(orderRepository);
    }

    @Bean
    public CancelOrderUseCase cancelOrderUseCase(
        OrderRepositoryPort orderRepository,
        DomainEventPublisherPort eventPublisher
    ) {
        return new CancelOrderService(orderRepository, eventPublisher);
    }
}
