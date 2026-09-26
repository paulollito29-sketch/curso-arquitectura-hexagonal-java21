# Módulo 06: Inyección de Dependencias, Configuración y Virtual Threads

En este módulo estudiamos el ensamblaje de la aplicación en el módulo `bootloader`, la inyección desacoplada de dependencias y el impacto revolucionario de los **Virtual Threads (Project Loom)** de **Java 21** en Spring Boot 3.

---

## 1. El Módulo Bootloader como Ensamblador

En Arquitectura Hexagonal, el **Bootloader** es el único módulo que conoce a todos los demás (`domain`, `application`, `infrastructure`).  
Su función es actuar como el **punto de composición (Composition Root)**:

```mermaid
graph TD
    subgraph Bootloader["Módulo bootloader (Composition Root)"]
        APP[HexagonalApplication]
        CONF[BeanConfiguration]
    end

    subgraph Adapters["Módulo infrastructure"]
        REST[OrderRestController]
        JPA[JpaOrderRepositoryAdapter]
        INMEM[InMemoryOrderRepositoryAdapter]
        STRIPE[StripeMockPaymentGatewayAdapter]
    end

    subgraph Core["Módulos domain & application"]
        UC[CreateOrderService / ProcessOrderPaymentService]
    end

    CONF -->|Instancia e Inyecta| UC
    CONF -->|Inyecta Adaptadores en| UC
    REST -->|Recibe Beans de Casos de Uso| UC
```

---

## 2. Inyección Desacoplada: `BeanConfiguration`

Observa cómo instanciamos los casos de uso en [BeanConfiguration.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/bootloader/src/main/java/com/curso/hexagonal/bootloader/config/BeanConfiguration.java):

```java
@Configuration
public class BeanConfiguration {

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
}
```

### ¿Por qué esta técnica es superior a anotar `@Service` en la clase?
1. **Dominio y Aplicación 100% agnósticos**: Ni `domain` ni `application` necesitan el jar `spring-context` en su classpath de compilación.
2. **Configuración explícita**: Al abrir `BeanConfiguration`, ves de un vistazo todo el mapa de dependencias de la aplicación en un único archivo.
3. **Sustitución condicional**: Podemos inyectar diferentes adaptadores según el perfil activo con `@Profile`.

---

## 3. Gestión de Perfiles (`dev` vs `prod`)

En `BeanConfiguration`:
```java
@Bean
@Profile("!prod")
public OrderRepositoryPort inMemoryOrderRepository() {
    return new InMemoryOrderRepositoryAdapter();
}

@Bean
@Profile("prod")
public OrderRepositoryPort jpaOrderRepository(
    SpringDataOrderJpaRepository jpaRepository,
    OrderEntityMapper mapper
) {
    return new JpaOrderRepositoryAdapter(jpaRepository, mapper);
}
```

- **Perfil `dev` (por defecto)**: Inicia en menos de 2 segundos. Ideal para desarrollo diario, tests rápidos o demostraciones sin necesidad de Docker.
- **Perfil `prod`**: Conecta a PostgreSQL 16, ejecuta las migraciones Flyway y valida el esquema JPA con Hibernate.

---

## 4. Virtual Threads (Project Loom) en Java 21 y Spring Boot 3

En arquitecturas tradicionales basadas en hilos de plataforma (Platform Threads / OS Threads), cada conexión HTTP consume un hilo del sistema operativo:
- Memoria aproximada por hilo: **~1 MB**.
- Límite práctico de hilos concurrentes: **~200 - 500 hilos**.
- Si una llamada a una pasarela externa o base de datos tarda 200 ms, el hilo del SO queda completamente bloqueado sin hacer trabajo útil de CPU.

### La Revolución de los Virtual Threads en Java 21:
- Son hilos administrados por la JVM, no por el kernel del sistema operativo.
- Memoria por hilo virtual: **~cuantos cientos de bytes**.
- Puedes tener **1,000,000 de Virtual Threads** en ejecución simultánea.
- Cuando un hilo virtual realiza una operación bloqueante (I/O en base de datos o llamada HTTP en `RestClient`), la JVM desasigna el hilo virtual del hilo transportador del sistema operativo (*carrier thread*) y lo vuelve a montar cuando el socket recibe los bytes de respuesta.

### Habilitación en Spring Boot 3
En [bootloader/src/main/resources/application.yml](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/bootloader/src/main/resources/application.yml):

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

¡Con esa única línea, Spring Boot 3 y Tomcat configuran automáticamente un ejecutor de Virtual Threads para atender todas las solicitudes HTTP entrantes y despachos asíncronos!
Esto otorga el mismo rendimiento masivo de la programación reactiva (WebFlux/Reactor) pero manteniendo el código síncrono, secuencial, legible y fácil de depurar.
