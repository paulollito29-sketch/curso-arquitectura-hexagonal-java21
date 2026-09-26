# Módulo 02: Modelado del Dominio Puro con Java 21

En este módulo exploramos cómo implementar un núcleo de negocio **100% puro**, libre de dependencias de frameworks y potenciado por las características idiomáticas más modernas de **Java 21**.

---

## 1. El Principio del Dominio Puro

Si inspeccionas el archivo [domain/pom.xml](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/pom.xml), observarás algo inusual en proyectos Java convencionales:

```xml
<dependencies>
    <!-- CERO dependencias en scope compile -->
    <!-- Solo JUnit 5 y AssertJ en scope test -->
</dependencies>
```

No hay dependencias de Spring Boot, Hibernate, Jackson ni Lombok. 

### ¿Por qué mantener el Dominio 100% puro?
1. **Longevidad y Mantenibilidad**: Los frameworks van y vienen (Struts, Spring 2, EJB, Quarkus), pero las reglas de negocio de una empresa ("un pedido pagado no se puede cancelar directamente") perduran durante décadas.
2. **Velocidad de Pruebas**: Al no requerir inicio de contextos de Spring, los tests unitarios del dominio se ejecutan en **milisegundos**.
3. **Imposibilidad de Corrupción**: Ningún desarrollador puede accidentalmente acoplar una regla de negocio a una transacción de Spring (`@Transactional`) o a un mapping de base de datos (`@OneToMany`).

---

## 2. Value Objects con `record` de Java 21

En Domain-Driven Design (DDD), un **Value Object** es un objeto que no posee identidad conceptual propia; se define enteramente por sus atributos y es **inmutable**.

Históricamente en Java, crear un Value Object requería:
- Declarar todos los campos `final`.
- Crear un constructor con validaciones.
- Implementar `equals()` y `hashCode()` manualmente.
- Implementar `toString()`.

Con los **Records de Java 21**, todo esto se logra de manera concisa y elegante mediante el **constructor compacto**:

### Ejemplo: El Value Object `Money`
Mira cómo implementamos [Money.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/valueobjects/Money.java):

```java
public record Money(BigDecimal amount, Currency currency) implements Comparable<Money> {

    public Money {
        Objects.requireNonNull(currency, "La divisa monetaria no puede ser nula.");
        if (amount == null) {
            throw new InvalidValueException("El importe monetario no puede ser nulo.");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidValueException("El importe monetario no puede ser negativo: " + amount);
        }
        amount = amount.setScale(2, RoundingMode.HALF_EVEN);
    }

    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }
    
    // Operaciones matemáticas de dominio...
}
```

#### Ventajas del Constructor Compacto:
- Se ejecuta antes de inicializar los campos del record.
- Normaliza los datos (fija escala a 2 decimales con redondeo financiero).
- Lanza excepciones si se violan las invariantes (por ejemplo, importes negativos).

Otros Value Objects en nuestro dominio:
- [`OrderId`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/valueobjects/OrderId.java): Envuelve un UUID validado, evitando el antipatrón *Primitive Obsession*.
- [`Quantity`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/valueobjects/Quantity.java): Asegura cantidades enteras estrictamente mayores a 0.
- [`ProductSku`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/valueobjects/ProductSku.java): Formatea y valida el código de producto en mayúsculas.
- [`Email`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/valueobjects/Email.java): Aplica expresiones regulares de formato e inmutabilidad.

---

## 3. Máquinas de Estado con `sealed interface` y Pattern Matching

Los estados de negocio tradicionales solían representarse como cadenas de texto (`String status = "PAID"`) o mediante un `enum OrderStatus`. Sin embargo, los `enums` presentan una limitación seria: **no pueden portar datos contextuales específicos de cada estado**.

Por ejemplo:
- Cuando un pedido está `PAID`, existe obligatoriamente un `transactionId` y un `paidAt`.
- Cuando un pedido está `CANCELLED`, existe un `reason` y un `cancelledAt`.
- Cuando está en `PENDING_PAYMENT`, esos campos son inexistentes (deben ser nulos si se usa un enum común, arriesgando `NullPointerException`).

### La Solución Idiomática de Java 21: Sealed Interfaces

Mira [OrderStatus.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/status/OrderStatus.java):

```java
public sealed interface OrderStatus permits 
    OrderStatus.Draft, 
    OrderStatus.PendingPayment, 
    OrderStatus.Paid, 
    OrderStatus.Cancelled, 
    OrderStatus.Failed {

    String code();

    record Draft() implements OrderStatus {
        @Override public String code() { return "DRAFT"; }
    }

    record PendingPayment() implements OrderStatus {
        @Override public String code() { return "PENDING_PAYMENT"; }
    }

    record Paid(Instant paidAt, String transactionId) implements OrderStatus {
        public Paid {
            Objects.requireNonNull(paidAt);
            Objects.requireNonNull(transactionId);
        }
        @Override public String code() { return "PAID"; }
    }

    record Cancelled(Instant cancelledAt, String reason) implements OrderStatus {
        // Validación obligatoria del motivo
        @Override public String code() { return "CANCELLED"; }
    }

    record Failed(Instant failedAt, String reason) implements OrderStatus {
        @Override public String code() { return "FAILED"; }
    }
}
```

### Pattern Matching para `switch` Exhaustivo

En la entidad [`Order.java`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/model/Order.java), cuando se intenta pagar un pedido, usamos el nuevo `switch` con pattern matching:

```java
public void markAsPaid(String transactionId) {
    switch (this.status) {
        case OrderStatus.PendingPayment pp -> {
            Instant now = Instant.now();
            this.status = new OrderStatus.Paid(now, transactionId);
            recordEvent(new DomainEvent.OrderPaidEvent(this.id, transactionId, this.totalAmount, now));
        }
        case OrderStatus.Paid p -> 
            throw new InvalidOrderStateException("El pedido ya fue pagado con anterioridad en: " + p.paidAt());
        case OrderStatus.Cancelled c -> 
            throw new InvalidOrderStateException("No se puede pagar un pedido cancelado. Motivo: " + c.reason());
        case OrderStatus.Failed f -> 
            throw new InvalidOrderStateException("No se puede pagar un pedido fallido. Motivo: " + f.reason());
        case OrderStatus.Draft d -> 
            throw new InvalidOrderStateException("No se puede pagar un pedido en borrador.");
    }
}
```

> **Verificación Exhaustiva en Compilación**:  
> Al ser una interfaz sellada (`sealed`), el compilador de Java 21 sabe exactamente cuáles son todos los subtipos posibles. Si en el futuro agregas un estado `OrderStatus.Refunded`, ¡el código no compilará hasta que gestiones ese caso explícitamente en el `switch`!

---

## 4. Agregados y Raíz de Agregado (*Aggregate Root*)

El Agregado es un clúster de entidades y objetos de valor que se tratan como una única unidad con propósitos de cambio de datos.

En nuestro sistema, [`Order`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/model/Order.java) es la **Raíz de Agregado**:
- Posee una colección de [`OrderItem`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/model/OrderItem.java).
- Nadie del exterior puede modificar los items directamente; cualquier adición o cálculo pasa por el agregador.
- Los items se exponen mediante listas inmutables (`Collections.unmodifiableList`).

---

## 5. Eventos de Dominio (*Domain Events*)

Los eventos de dominio expresan hechos consumados de negocio en tiempo pasado. 

En [DomainEvent.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/main/java/com/curso/hexagonal/domain/events/DomainEvent.java):
```java
public sealed interface DomainEvent permits 
    DomainEvent.OrderCreatedEvent,
    DomainEvent.OrderPaidEvent,
    DomainEvent.OrderCancelledEvent,
    DomainEvent.OrderFailedEvent {

    Instant occurredOn();
    OrderId orderId();

    record OrderCreatedEvent(OrderId orderId, CustomerId customerId, Money totalAmount, Instant occurredOn) implements DomainEvent {}
    record OrderPaidEvent(OrderId orderId, String transactionId, Money totalAmount, Instant occurredOn) implements DomainEvent {}
    // ...
}
```

El agregado acumula los eventos ocurridos durante sus métodos de negocio en una lista interna y los libera ordenadamente a través del método `pullDomainEvents()`:

```java
public List<DomainEvent> pullDomainEvents() {
    List<DomainEvent> events = List.copyOf(this.domainEvents);
    this.domainEvents.clear();
    return events;
}
```
Esto permite que la capa de aplicación despache los eventos hacia el exterior (mensajería, auditoría o logs) sólo después de que la operación de negocio y su persistencia hayan tenido éxito.
