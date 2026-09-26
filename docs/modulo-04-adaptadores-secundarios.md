# Módulo 04: Adaptadores Secundarios (Driven) y Persistencia Dual

Los **Adaptadores Secundarios (Driven / Secondary Adapters)** son los componentes que implementan los **Puertos de Salida**. En este módulo veremos cómo la Arquitectura Hexagonal permite una flexibilidad inigualable: tener múltiples implementaciones para un mismo puerto y alternar entre ellas sin tocar el dominio.

---

## 1. El Poder de la Persistencia Dual

En nuestro proyecto hemos implementado **dos adaptadores de persistencia distintos** para el mismo puerto [`OrderRepositoryPort`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/main/java/com/curso/hexagonal/application/ports/out/OrderRepositoryPort.java):

```mermaid
classDiagram
    class OrderRepositoryPort {
        <<interface>>
        +save(Order order) Order
        +findById(OrderId id) Optional~Order~
        +findAll() List~Order~
    }

    class InMemoryOrderRepositoryAdapter {
        -Map~OrderId, Order~ storage
        +save(Order order) Order
        +findById(OrderId id) Optional~Order~
        +findAll() List~Order~
    }

    class JpaOrderRepositoryAdapter {
        -SpringDataOrderJpaRepository jpaRepository
        -OrderEntityMapper mapper
        +save(Order order) Order
        +findById(OrderId id) Optional~Order~
        +findAll() List~Order~
    }

    OrderRepositoryPort <|.. InMemoryOrderRepositoryAdapter : Implementa
    OrderRepositoryPort <|.. JpaOrderRepositoryAdapter : Implementa
```

### A. Adaptador en Memoria ([InMemoryOrderRepositoryAdapter.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/out/persistence/inmemory/InMemoryOrderRepositoryAdapter.java))
- Utiliza un `ConcurrentHashMap<OrderId, Order>`.
- **Ventaja**: Permite clonar el repositorio y ejecutar la aplicación inmediatamente con `./mvnw spring-boot:run` sin requerir Docker, conexiones a bases de datos ni migraciones.
- Los tests unitarios y de integración de casos de uso se ejecutan en **10 milisegundos**.

### B. Adaptador Relacional JPA ([JpaOrderRepositoryAdapter.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/out/persistence/jpa/JpaOrderRepositoryAdapter.java))
- Utiliza Spring Data JPA (`SpringDataOrderJpaRepository`), Hibernate y PostgreSQL.
- Se activa en producción mediante el perfil `--spring.profiles.active=prod`.
- Administra transacciones con `@Transactional` en el adaptador, manteniendo el caso de uso desacoplado de la tecnología de persistencia.

---

## 2. El Mapeo de Entidades: Separando Dominio de Persistencia

Uno de los errores más dañinos en el desarrollo con Spring Boot es colocar `@Entity` sobre la clase de negocio `Order`.

### ¿Por qué tener entidades JPA separadas?
| Entidad de Dominio (`Order`) | Entidad JPA (`OrderJpaEntity`) |
| :--- | :--- |
| Vive en `domain` (Java puro) | Vive en `infrastructure` (JPA/Hibernate) |
| Creada para **reglas de negocio** e invariantes | Creada para **esquemas relacionales** y tablas |
| Inmutable en sus atributos clave | Requiere constructor vacío y mutabilidad para Hibernate |
| Usa records (`Money`, `OrderId`) | Usa tipos primitivos o columnas (`BigDecimal`, `UUID`) |
| Invariantes aseguradas en constructor | Puede quedar en estado inválido durante hydration |

### El Mapeador ([OrderEntityMapper.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/out/persistence/jpa/OrderEntityMapper.java))

El mapeador actúa como el puente traductor:
- **`toJpaEntity(Order)`**: Extrae los valores del agregado usando pattern matching de Java 21 y construye la jerarquía relacional `OrderJpaEntity` + `OrderItemJpaEntity`.
- **`toDomain(OrderJpaEntity)`**: Reconstruye el agregado invocando `Order.reconstitute(...)` con su estado strongly-typed (`OrderStatus.Paid`, `OrderStatus.Cancelled`, etc.) sin disparar eventos de dominio espurios.

---

## 3. Migraciones de Esquema Reproducibles con Flyway

En el módulo `bootloader`, la migración [V1__init_orders_schema.sql](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/bootloader/src/main/resources/db/migration/V1__init_orders_schema.sql) define el esquema SQL para PostgreSQL:

```sql
CREATE TABLE IF NOT EXISTS orders (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    status_code VARCHAR(50) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    transaction_id VARCHAR(100),
    paid_at TIMESTAMP WITH TIME ZONE,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    reason VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    sku VARCHAR(100) NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    quantity INTEGER NOT NULL
);
```

---

## 4. Adaptador de Pasarela de Pagos con `RestClient` de Spring Boot 3

En [StripeMockPaymentGatewayAdapter.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/out/external/payment/StripeMockPaymentGatewayAdapter.java), utilizamos el nuevo `RestClient` introducido en Spring Boot 3 / Spring Framework 6.

### ¿Por qué `RestClient` en lugar de `RestTemplate` o `WebClient`?
1. **Sustituto moderno de `RestTemplate`**: `RestTemplate` está en modo mantenimiento. `RestClient` ofrece una API fluida y síncrona inspirada en `WebClient`.
2. **Sinergia perfecta con Virtual Threads**: No requiere las complejidades reactivas de Project Reactor (Mono/Flux). En Java 21, una llamada bloqueante en un hilo virtual suspende el hilo virtual sin retener el hilo nativo del sistema operativo.
