package com.curso.hexagonal.infrastructure.adapters.in.rest;

import com.curso.hexagonal.application.dto.CreateOrderCommand;
import com.curso.hexagonal.application.dto.OrderItemCommand;
import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.dto.ProcessPaymentCommand;
import com.curso.hexagonal.application.ports.in.CancelOrderUseCase;
import com.curso.hexagonal.application.ports.in.CreateOrderUseCase;
import com.curso.hexagonal.application.ports.in.GetOrderUseCase;
import com.curso.hexagonal.application.ports.in.ProcessOrderPaymentUseCase;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.CancelOrderRequest;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.CreateOrderRequest;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.ProcessPaymentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/**
 * Adaptador Primario (Driving Adapter / Primary Adapter).
 * Expone la API REST utilizando Spring MVC, traduciendo peticiones HTTP
 * en llamadas hacia los Puertos de Entrada (Inbound Ports / Use Cases).
 * 
 * Regla de Oro Hexagonal:
 * El controlador JAMÁS accede a repositorios, bases de datos o servicios externos;
 * interactúa exclusivamente a través de los casos de uso.
 */
@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Endpoints para la gestión del ciclo de vida de pedidos")
public class OrderRestController {

    private final CreateOrderUseCase createOrderUseCase;
    private final ProcessOrderPaymentUseCase processPaymentUseCase;
    private final GetOrderUseCase getOrderUseCase;
    private final CancelOrderUseCase cancelOrderUseCase;

    public OrderRestController(
        CreateOrderUseCase createOrderUseCase,
        ProcessOrderPaymentUseCase processPaymentUseCase,
        GetOrderUseCase getOrderUseCase,
        CancelOrderUseCase cancelOrderUseCase
    ) {
        this.createOrderUseCase = Objects.requireNonNull(createOrderUseCase);
        this.processPaymentUseCase = Objects.requireNonNull(processPaymentUseCase);
        this.getOrderUseCase = Objects.requireNonNull(getOrderUseCase);
        this.cancelOrderUseCase = Objects.requireNonNull(cancelOrderUseCase);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un nuevo pedido en estado PENDING_PAYMENT")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        List<OrderItemCommand> itemCommands = request.items().stream()
            .map(item -> new OrderItemCommand(
                item.sku(),
                item.productName(),
                item.unitPrice(),
                item.currency(),
                item.quantity()
            ))
            .toList();

        CreateOrderCommand command = new CreateOrderCommand(request.customerId(), itemCommands);
        OrderResponse response = createOrderUseCase.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Obtener los detalles de un pedido por su ID")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable String orderId) {
        OrderResponse response = getOrderUseCase.execute(orderId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Listar todos los pedidos registrados")
    public ResponseEntity<List<OrderResponse>> listAllOrders() {
        return ResponseEntity.ok(getOrderUseCase.executeListAll());
    }

    @PostMapping("/{orderId}/pay")
    @Operation(summary = "Procesar el cobro de un pedido mediante pasarela externa")
    public ResponseEntity<OrderResponse> payOrder(
        @PathVariable String orderId,
        @Valid @RequestBody ProcessPaymentRequest request
    ) {
        ProcessPaymentCommand command = new ProcessPaymentCommand(orderId, request.paymentMethodToken());
        OrderResponse response = processPaymentUseCase.execute(command);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancelar un pedido existente")
    public ResponseEntity<OrderResponse> cancelOrder(
        @PathVariable String orderId,
        @Valid @RequestBody CancelOrderRequest request
    ) {
        OrderResponse response = cancelOrderUseCase.execute(orderId, request.reason());
        return ResponseEntity.ok(response);
    }
}
