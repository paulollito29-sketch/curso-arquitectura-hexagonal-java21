package com.curso.hexagonal.domain.status;

import java.time.Instant;
import java.util.Objects;

/**
 * Estado del pedido modelado mediante una 'sealed interface' de Java 21.
 * 
 * Enfoque Idiomático de Java 21:
 * - Reemplaza los enums planos cuando ciertos estados requieren metadatos propios.
 * - Permite 'Pattern Matching for switch' exhaustivo en tiempo de compilación.
 * - Un pedido en estado 'Paid' contiene obligatoriamente la fecha y el ID de transacción,
 *   mientras que un pedido 'Draft' no tiene esos campos (imposible incurrir en NullPointer).
 */
public sealed interface OrderStatus permits 
    OrderStatus.Draft, 
    OrderStatus.PendingPayment, 
    OrderStatus.Paid, 
    OrderStatus.Cancelled, 
    OrderStatus.Failed {

    String code();

    record Draft() implements OrderStatus {
        @Override
        public String code() {
            return "DRAFT";
        }
    }

    record PendingPayment() implements OrderStatus {
        @Override
        public String code() {
            return "PENDING_PAYMENT";
        }
    }

    record Paid(Instant paidAt, String transactionId) implements OrderStatus {
        public Paid {
            Objects.requireNonNull(paidAt, "paidAt no puede ser nulo");
            Objects.requireNonNull(transactionId, "transactionId no puede ser nulo");
        }

        @Override
        public String code() {
            return "PAID";
        }
    }

    record Cancelled(Instant cancelledAt, String reason) implements OrderStatus {
        public Cancelled {
            Objects.requireNonNull(cancelledAt, "cancelledAt no puede ser nulo");
            Objects.requireNonNull(reason, "reason no puede ser nula");
        }

        @Override
        public String code() {
            return "CANCELLED";
        }
    }

    record Failed(Instant failedAt, String reason) implements OrderStatus {
        public Failed {
            Objects.requireNonNull(failedAt, "failedAt no puede ser nulo");
            Objects.requireNonNull(reason, "reason no puede ser nula");
        }

        @Override
        public String code() {
            return "FAILED";
        }
    }
}
