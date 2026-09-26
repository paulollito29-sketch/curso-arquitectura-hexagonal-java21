package com.curso.hexagonal.bootloader.integration;

import com.curso.hexagonal.bootloader.HexagonalApplication;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.CancelOrderRequest;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.CreateOrderRequest;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.OrderItemRequest;
import com.curso.hexagonal.infrastructure.adapters.in.rest.dto.ProcessPaymentRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = HexagonalApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class OrderLifecycleIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String getBaseUrl() {
        return "http://localhost:" + port + "/api/v1/orders";
    }

    @Test
    @DisplayName("Flujo completo E2E: Crear pedido -> Consultar -> Pagar -> Rechazo de cancelación")
    void shouldExecuteFullOrderLifecycle() {
        UUID customerId = UUID.randomUUID();

        // 1. Crear nuevo pedido
        CreateOrderRequest createRequest = new CreateOrderRequest(
            customerId.toString(),
            List.of(
                new OrderItemRequest("LAPTOP-PRO-16", "Laptop Pro", BigDecimal.valueOf(1200.00), "USD", 1),
                new OrderItemRequest("MOUSE-ERG-01", "Mouse", BigDecimal.valueOf(45.00), "USD", 2)
            )
        );

        ResponseEntity<Map> createResponse = restTemplate.postForEntity(
            getBaseUrl(),
            createRequest,
            Map.class
        );

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map createBody = createResponse.getBody();
        assertThat(createBody).isNotNull();
        String orderId = (String) createBody.get("orderId");
        assertThat(orderId).isNotNull();
        assertThat(createBody.get("statusCode")).isEqualTo("PENDING_PAYMENT");
        assertThat(createBody.get("totalAmount")).isEqualTo(1290.0);

        // 2. Consultar el pedido recién creado
        ResponseEntity<Map> getResponse = restTemplate.getForEntity(
            getBaseUrl() + "/" + orderId,
            Map.class
        );

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().get("orderId")).isEqualTo(orderId);

        // 3. Procesar el pago con éxito
        ProcessPaymentRequest paymentRequest = new ProcessPaymentRequest("tok_visa_valid");
        ResponseEntity<Map> payResponse = restTemplate.postForEntity(
            getBaseUrl() + "/" + orderId + "/pay",
            paymentRequest,
            Map.class
        );

        assertThat(payResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map payBody = payResponse.getBody();
        assertThat(payBody.get("statusCode")).isEqualTo("PAID");
        assertThat(payBody.get("transactionId")).isNotNull();
        assertThat(payBody.get("paidAt")).isNotNull();

        // 4. Intentar cancelar un pedido ya pagado (Debe responder 409 Conflict con ProblemDetail)
        CancelOrderRequest cancelRequest = new CancelOrderRequest("Quiero cancelar mi compra");
        ResponseEntity<Map> cancelResponse = restTemplate.exchange(
            getBaseUrl() + "/" + orderId + "/cancel",
            HttpMethod.POST,
            new HttpEntity<>(cancelRequest),
            Map.class
        );

        assertThat(cancelResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map conflictBody = cancelResponse.getBody();
        assertThat(conflictBody.get("title")).isEqualTo("Conflicto en Estado del Pedido");
        assertThat(conflictBody.get("errorCode")).isEqualTo("INVALID_ORDER_STATE");

        // 5. Listar todos los pedidos
        ResponseEntity<List> listResponse = restTemplate.getForEntity(
            getBaseUrl(),
            List.class
        );

        assertThat(listResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listResponse.getBody()).isNotEmpty();
    }
}
