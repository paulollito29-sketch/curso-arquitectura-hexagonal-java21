package com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa;

import com.curso.hexagonal.domain.model.Order;
import com.curso.hexagonal.domain.model.OrderItem;
import com.curso.hexagonal.domain.status.OrderStatus;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Money;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import org.springframework.stereotype.Component;

import java.util.Currency;
import java.util.List;

/**
 * Mapper que transforma bidireccionalmente entre el Agregado de Dominio (Order)
 * y la entidad relacional de persistencia (OrderJpaEntity).
 * 
 * Regla de Oro Hexagonal:
 * El dominio NUNCA se adapta a la base de datos; la infraestructura se adapta al dominio.
 */
@Component
public class OrderEntityMapper {

    public OrderJpaEntity toJpaEntity(Order domainOrder) {
        OrderJpaEntity entity = new OrderJpaEntity(
            domainOrder.getId().value(),
            domainOrder.getCustomerId().value(),
            domainOrder.getStatus().code(),
            domainOrder.getTotalAmount().amount(),
            domainOrder.getTotalAmount().currency().getCurrencyCode(),
            domainOrder.getCreatedAt()
        );

        // Pattern matching de Java 21 para extraer detalles de estado
        switch (domainOrder.getStatus()) {
            case OrderStatus.Paid p -> {
                entity.setTransactionId(p.transactionId());
                entity.setPaidAt(p.paidAt());
            }
            case OrderStatus.Cancelled c -> {
                entity.setCancelledAt(c.cancelledAt());
                entity.setReason(c.reason());
            }
            case OrderStatus.Failed f -> {
                entity.setCancelledAt(f.failedAt());
                entity.setReason(f.reason());
            }
            case OrderStatus.Draft d -> {}
            case OrderStatus.PendingPayment pp -> {}
        }

        // Mapear items asociados
        for (OrderItem item : domainOrder.getItems()) {
            OrderItemJpaEntity itemEntity = new OrderItemJpaEntity(
                entity,
                item.getSku().value(),
                item.getProductName(),
                item.getUnitPrice().amount(),
                item.getUnitPrice().currency().getCurrencyCode(),
                item.getQuantity().value()
            );
            entity.addItem(itemEntity);
        }

        return entity;
    }

    public Order toDomain(OrderJpaEntity entity) {
        OrderId orderId = new OrderId(entity.getId());
        CustomerId customerId = new CustomerId(entity.getCustomerId());
        Currency currency = Currency.getInstance(entity.getCurrency());
        Money totalAmount = Money.of(entity.getTotalAmount(), currency);

        // Reconstrucción del estado fuertemente tipado
        OrderStatus status = switch (entity.getStatusCode()) {
            case "PAID" -> new OrderStatus.Paid(entity.getPaidAt(), entity.getTransactionId());
            case "CANCELLED" -> new OrderStatus.Cancelled(entity.getCancelledAt(), entity.getReason());
            case "FAILED" -> new OrderStatus.Failed(
                entity.getCancelledAt() != null ? entity.getCancelledAt() : entity.getCreatedAt(),
                entity.getReason() != null ? entity.getReason() : "Fallo de procesamiento"
            );
            case "DRAFT" -> new OrderStatus.Draft();
            default -> new OrderStatus.PendingPayment();
        };

        // Reconstrucción de items
        List<OrderItem> items = entity.getItems().stream()
            .map(itemEntity -> new OrderItem(
                ProductSku.of(itemEntity.getSku()),
                itemEntity.getProductName(),
                Money.of(itemEntity.getUnitPrice(), Currency.getInstance(itemEntity.getCurrency())),
                Quantity.of(itemEntity.getQuantity())
            ))
            .toList();

        return Order.reconstitute(
            orderId,
            customerId,
            status,
            items,
            totalAmount,
            entity.getCreatedAt()
        );
    }
}
