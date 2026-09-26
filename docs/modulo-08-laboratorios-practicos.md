# Módulo 08: Laboratorios Prácticos y Retos de Extensión (Labs)

¡Felicitaciones por llegar al módulo práctico! En este capítulo pondrás a prueba tus conocimientos extendiendo el sistema con nuevas características empresariales mediante retos guiados paso a paso.

---

## Reto 1: Cupones de Descuento Porcentuales en el Dominio

### Objetivo:
Permitir aplicar un descuento porcentual (ej: 10%, 20%) sobre el total del pedido al momento de su creación.

### Requisitos de Negocio:
1. Crear un nuevo Value Object `DiscountPercentage` como un `record` de Java 21 en `domain.valueobjects`.
   - Invariante: El porcentaje debe estar estrictamente entre `0` y `100`. No puede ser negativo ni mayor a 100.
2. Modificar el agregado `Order` para aceptar opcionalmente un `DiscountPercentage`.
3. El total del pedido debe reflejar la resta del descuento antes de emitir `OrderCreatedEvent`.

### Solución Paso a Paso:

#### 1. Crear el Value Object `DiscountPercentage.java` en `domain`:
```java
package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record DiscountPercentage(BigDecimal value) {
    public static final DiscountPercentage ZERO = new DiscountPercentage(BigDecimal.ZERO);

    public DiscountPercentage {
        if (value == null) {
            throw new InvalidValueException("El porcentaje de descuento no puede ser nulo.");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new InvalidValueException("El porcentaje de descuento debe estar entre 0 y 100. Recibido: " + value);
        }
        value = value.setScale(2, RoundingMode.HALF_EVEN);
    }

    public static DiscountPercentage of(double percent) {
        return new DiscountPercentage(BigDecimal.valueOf(percent));
    }

    public Money applyDiscount(Money original) {
        if (value.compareTo(BigDecimal.ZERO) == 0) return original;
        BigDecimal discountFactor = value.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_EVEN);
        BigDecimal discountAmount = original.amount().multiply(discountFactor).setScale(2, RoundingMode.HALF_EVEN);
        return original.subtract(Money.of(discountAmount, original.currency()));
    }
}
```

#### 2. Escribir la prueba unitaria en `domain`:
```java
@Test
void shouldApplyDiscountCorrectly() {
    Money original = Money.usd(100.00);
    DiscountPercentage discount = DiscountPercentage.of(20.0);
    Money discounted = discount.applyDiscount(original);

    assertThat(discounted.amount()).isEqualByComparingTo(new BigDecimal("80.00"));
}
```

---

## Reto 2: Puerto y Adaptador de Notificaciones por Email

### Objetivo:
Notificar al cliente cuando su pedido ha sido pagado exitosamente, sin acoplar la capa de aplicación a un proveedor de correo (SendGrid, AWS SES, JavaMail).

### Requisitos de Arquitectura:
1. Crear un **Puerto de Salida (Driven Port)**: `EmailNotificationPort` en `application.ports.out`.
2. Crear un **Adaptador Secundario**: `LoggingEmailNotificationAdapter` en `infrastructure.adapters.out.external.notification`.
3. Inyectar el nuevo puerto en `BeanConfiguration` sin modificar la arquitectura hexagonal existente.

### Solución Paso a Paso:

#### 1. Crear la interfaz del puerto en `application`:
```java
package com.curso.hexagonal.application.ports.out;

import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.OrderId;

public interface EmailNotificationPort {
    void sendOrderPaidConfirmation(OrderId orderId, CustomerId customerId, String transactionId);
}
```

#### 2. Implementar el adaptador en `infrastructure`:
```java
package com.curso.hexagonal.infrastructure.adapters.out.external.notification;

import com.curso.hexagonal.application.ports.out.EmailNotificationPort;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoggingEmailNotificationAdapter implements EmailNotificationPort {
    private static final Logger log = LoggerFactory.getLogger(LoggingEmailNotificationAdapter.class);

    @Override
    public void sendOrderPaidConfirmation(OrderId orderId, CustomerId customerId, String transactionId) {
        log.info("📧 [EMAIL ENVIADO] Confirmación de pago para cliente {} sobre orden {}. Transacción: {}",
            customerId, orderId, transactionId);
    }
}
```

#### 3. Registrar el Bean en `BeanConfiguration`:
```java
@Bean
@ConditionalOnMissingBean(EmailNotificationPort.class)
public EmailNotificationPort emailNotificationPort() {
    return new LoggingEmailNotificationAdapter();
}
```

---

## Reto 3: Nuevo Caso de Uso de Reembolso Parcial / Total

### Objetivo:
Implementar el caso de uso `RefundOrderUseCase` para pedidos que ya se encuentran en estado `PAID`.

### Pasos Sugeridos:
1. Agregar una nueva transición de estado `OrderStatus.Refunded(Instant refundedAt, String refundTxId, String reason)` a la `sealed interface OrderStatus`.
2. Observar cómo el compilador de Java 21 te asiste con los `switch` exhaustivos en `Order.java` y `OrderEntityMapper.java`.
3. Crear el puerto de entrada `RefundOrderUseCase` y su servicio `RefundOrderService`.
4. Exponer el endpoint HTTP `POST /api/v1/orders/{orderId}/refund` en `OrderRestController`.
5. Ejecutar `./mvnw clean test` y verificar que todas las reglas de `HexagonalArchitectureTest` sigan pasando en verde.
