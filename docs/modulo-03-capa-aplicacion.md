# Módulo 03: Puertos y Casos de Uso (Capa de Aplicación)

La **Capa de Aplicación** es la orquestadora del hexágono. Contiene la lógica de negocio orientada a casos de uso específicos del sistema. En este capítulo veremos cómo se diseñan los **Puertos de Entrada**, los **Puertos de Salida** y cómo se implementan los **Servicios de Aplicación**.

---

## 1. La Responsabilidad de la Capa de Aplicación

La capa de aplicación no contiene reglas de dominio profundas (por ejemplo: "cómo se calcula el subtotal de un item" le pertenece a `OrderItem`).  
Su misión es **coordinar el flujo de trabajo**:

```mermaid
sequenceDiagram
    autonumber
    actor Cliente as Adaptador Primario (REST Controller)
    participant UC as CreateOrderService (Inbound Port)
    participant Inv as InventoryPort (Outbound Port)
    participant Dom as Order (Aggregate Root)
    participant Repo as OrderRepositoryPort (Outbound Port)
    participant Pub as DomainEventPublisherPort (Outbound Port)

    Cliente->>UC: execute(CreateOrderCommand)
    UC->>Inv: checkAndReserveStock(sku, quantity)
    alt Stock no disponible
        Inv-->>UC: false
        UC-->>Cliente: Lanza InsufficientStockException
    end
    Inv-->>UC: true
    UC->>Dom: Order.create(orderId, customerId, items)
    Dom-->>UC: order (con OrderCreatedEvent registrado)
    UC->>Repo: save(order)
    Repo-->>UC: savedOrder
    UC->>Dom: pullDomainEvents()
    Dom-->>UC: [OrderCreatedEvent]
    UC->>Pub: publishAll([OrderCreatedEvent])
    UC-->>Cliente: OrderResponse
```

---

## 2. Puertos de Entrada (Inbound / Driving Ports)

Los puertos de entrada definen las operaciones que los clientes externos (REST, GraphQL, colas, CLI) pueden solicitar. 

En nuestro código:
- [`CreateOrderUseCase`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/in/CreateOrderUseCase.java):
  ```java
  public interface CreateOrderUseCase {
      OrderResponse execute(CreateOrderCommand command);
  }
  ```
- [`ProcessOrderPaymentUseCase`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/in/ProcessOrderPaymentUseCase.java):
  ```java
  public interface ProcessOrderPaymentUseCase {
      OrderResponse execute(ProcessPaymentCommand command);
  }
  ```
- [`GetOrderUseCase`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/in/GetOrderUseCase.java)
- [`CancelOrderUseCase`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/in/CancelOrderUseCase.java)

> **Buena Práctica**: Diseñar interfaces de casos de uso bajo el principio de **Segregación de Interfaces (ISP)**. Cada caso de uso tiene una única responsabilidad clara (`execute`), evitando interfaces gigantescas con 40 métodos como `OrderManagementService`.

---

## 3. Puertos de Salida (Outbound / Driven Ports)

Los puertos de salida representan las necesidades del hexágono hacia el mundo exterior:

- [`OrderRepositoryPort`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/out/OrderRepositoryPort.java):
  ```java
  public interface OrderRepositoryPort {
      Order save(Order order);
      Optional<Order> findById(OrderId id);
      List<Order> findAll();
  }
  ```
- [`PaymentGatewayPort`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/out/PaymentGatewayPort.java):
  ```java
  public interface PaymentGatewayPort {
      PaymentResult processPayment(OrderId orderId, Money amount, String paymentMethodToken);
  }
  ```
- [`InventoryPort`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/out/InventoryPort.java)
- [`DomainEventPublisherPort`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/out/DomainEventPublisherPort.java)

---

## 4. DTOs de Frontera: Evitar la Fuga del Dominio

Un error recurrente en proyectos novatos es devolver la entidad `Order` directamente al controlador REST:
- `Order` tiene métodos de mutación de estado que el controlador no debería ver.
- Forzaría a Jackson a serializar entidades que podrían tener lógica de ciclo de vida compleja.

Por ello, usamos **DTOs inmutables con records de Java 21**:
- **Comandos de entrada**: [`CreateOrderCommand`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/dto/CreateOrderCommand.java), [`ProcessPaymentCommand`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/dto/ProcessPaymentCommand.java).
- **Respuestas**: [`OrderResponse`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/dto/OrderResponse.java).

En [OrderResponse.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/dto/OrderResponse.java), transformamos la entidad de dominio a DTO mediante pattern matching:

```java
switch (order.getStatus()) {
    case OrderStatus.Paid p -> {
        transactionId = p.transactionId();
        paidAt = p.paidAt();
    }
    case OrderStatus.Cancelled c -> {
        cancelledAt = c.cancelledAt();
        reason = c.reason();
    }
    // ...
}
```

---

## 5. Implementación del Servicio de Aplicación: POJOs Puros

Observa [CreateOrderService.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/service/CreateOrderService.java):

```java
public class CreateOrderService implements CreateOrderUseCase {

    private final OrderRepositoryPort orderRepository;
    private final InventoryPort inventoryPort;
    private final DomainEventPublisherPort eventPublisher;

    public CreateOrderService(
        OrderRepositoryPort orderRepository,
        InventoryPort inventoryPort,
        DomainEventPublisherPort eventPublisher
    ) {
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.inventoryPort = Objects.requireNonNull(inventoryPort);
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
    }

    @Override
    public OrderResponse execute(CreateOrderCommand command) {
        // ... orquestación limpia sin anotaciones de Spring
    }
}
```

### ¿Por qué NO usar `@Service` ni `@Autowired` aquí?
1. **Independencia del Contenedor**: Puedes instanciar `new CreateOrderService(repo, inv, pub)` en cualquier entorno: un test unitario, un job por línea de comandos o un framework distinto.
2. **Claridad de Dependencias**: Todas las dependencias son `final` e inyectadas por constructor.
3. **El ensamble se delega al módulo exterior**: En el módulo `bootloader`, definimos una clase `@Configuration` que instancia estos servicios.
