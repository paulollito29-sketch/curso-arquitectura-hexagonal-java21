package com.curso.hexagonal.infrastructure.adapters.in.rest;

import com.curso.hexagonal.application.dto.CreateOrderCommand;
import com.curso.hexagonal.application.dto.OrderItemResponse;
import com.curso.hexagonal.application.dto.OrderResponse;
import com.curso.hexagonal.application.ports.in.CancelOrderUseCase;
import com.curso.hexagonal.application.ports.in.CreateOrderUseCase;
import com.curso.hexagonal.application.ports.in.GetOrderUseCase;
import com.curso.hexagonal.application.ports.in.ProcessOrderPaymentUseCase;
import com.curso.hexagonal.domain.exceptions.OrderNotFoundException;
import com.curso.hexagonal.domain.valueobjects.OrderId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderRestControllerTest {

    private MockMvc mockMvc;
    private CreateOrderUseCase createOrderUseCase;
    private ProcessOrderPaymentUseCase processPaymentUseCase;
    private GetOrderUseCase getOrderUseCase;
    private CancelOrderUseCase cancelOrderUseCase;

    @BeforeEach
    void setUp() {
        createOrderUseCase = mock(CreateOrderUseCase.class);
        processPaymentUseCase = mock(ProcessOrderPaymentUseCase.class);
        getOrderUseCase = mock(GetOrderUseCase.class);
        cancelOrderUseCase = mock(CancelOrderUseCase.class);

        OrderRestController controller = new OrderRestController(
            createOrderUseCase,
            processPaymentUseCase,
            getOrderUseCase,
            cancelOrderUseCase
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    @DisplayName("POST /api/v1/orders debe responder 201 Created al crear un pedido válido")
    void shouldCreateOrderAndReturn201() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        OrderResponse mockResponse = new OrderResponse(
            orderId.toString(),
            customerId.toString(),
            "PENDING_PAYMENT",
            BigDecimal.valueOf(150.00),
            "USD",
            Instant.now(),
            null,
            null,
            null,
            null,
            List.of(new OrderItemResponse("SKU-1", "Teclado", BigDecimal.valueOf(150.00), "USD", 1, BigDecimal.valueOf(150.00)))
        );

        when(createOrderUseCase.execute(any(CreateOrderCommand.class))).thenReturn(mockResponse);

        String jsonPayload = """
            {
                "customerId": "%s",
                "items": [
                    {
                        "sku": "SKU-1",
                        "productName": "Teclado",
                        "unitPrice": 150.00,
                        "currency": "USD",
                        "quantity": 1
                    }
                ]
            }
            """.formatted(customerId);

        mockMvc.perform(post("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.orderId").value(orderId.toString()))
            .andExpect(jsonPath("$.statusCode").value("PENDING_PAYMENT"))
            .andExpect(jsonPath("$.totalAmount").value(150.00));
    }

    @Test
    @DisplayName("GET /api/v1/orders/{id} debe responder 404 ProblemDetail cuando el pedido no existe")
    void shouldReturn404WhenOrderNotFound() throws Exception {
        String nonExistentId = UUID.randomUUID().toString();
        when(getOrderUseCase.execute(nonExistentId)).thenThrow(new OrderNotFoundException(OrderId.of(nonExistentId)));

        mockMvc.perform(get("/api/v1/orders/{orderId}", nonExistentId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Pedido No Encontrado"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.errorCode").value("ORDER_NOT_FOUND"));
    }
}
