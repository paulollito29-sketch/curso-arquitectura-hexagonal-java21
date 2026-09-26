# Módulo 05: Adaptadores Primarios (Driving) y Exposición REST

Los **Adaptadores Primarios (Driving / Primary Adapters)** son la puerta de entrada a la aplicación. En este módulo analizamos la construcción de la API REST con Spring MVC, la validación en la frontera y el manejo uniforme de errores con el estándar RFC 7807.

---

## 1. El Rol del Adaptador Primario

El adaptador primario tiene una única misión: **traducir el protocolo exterior (HTTP/JSON) a llamadas a los Puertos de Entrada del Hexágono**.

```
[ Petición HTTP POST /api/v1/orders ]
                  ↓
[ Deserialización JSON a CreateOrderRequest (Bean Validation) ]
                  ↓
[ Transformación a CreateOrderCommand ]
                  ↓
[ Invocación de CreateOrderUseCase.execute(command) ]
                  ↓
[ Retorno de OrderResponse con Código HTTP 201 Created ]
```

---

## 2. El Controlador REST ([OrderRestController.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/in/rest/OrderRestController.java))

```java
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
        this.createOrderUseCase = createOrderUseCase;
        this.processPaymentUseCase = processPaymentUseCase;
        this.getOrderUseCase = getOrderUseCase;
        this.cancelOrderUseCase = cancelOrderUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        var command = new CreateOrderCommand(request.customerId(), ...);
        var response = createOrderUseCase.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
```

### Reglas de Diseño del Controlador:
1. **Inyección exclusiva de interfaces de casos de uso**: Nunca inyectar repositorios, entidades JPA ni servicios de infraestructura directamente en el controlador.
2. **DTOs de petición propios**: [`CreateOrderRequest`](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/in/rest/dto/CreateOrderRequest.java) pertenece a la capa web. Permite evolucionar el contrato HTTP (anotaciones `@JsonProperty`, `@Valid`, `@NotBlank`) sin ensuciar la capa de aplicación.

---

## 3. Validación en la Frontera (Edge Validation)

Validamos los datos tan pronto como entran en el sistema mediante **Jakarta Bean Validation**:

```java
public record OrderItemRequest(
    @NotBlank(message = "El SKU del producto es obligatorio")
    String sku,

    @NotNull(message = "El precio unitario es obligatorio")
    @DecimalMin(value = "0.01", message = "El precio unitario debe ser al menos 0.01")
    BigDecimal unitPrice,

    @Min(value = 1, message = "La cantidad mínima por artículo es 1")
    int quantity
) {}
```

Si el payload es inválido, Spring intercepta el error antes de invocar cualquier lógica de negocio y responde con un código HTTP `400 Bad Request`.

---

## 4. Manejo Global de Errores con RFC 7807 (`ProblemDetail`)

En Spring Boot 3, el estándar industrial para reportar errores en APIs REST es el **RFC 7807 (Problem Details for HTTP APIs)**.

En [GlobalExceptionHandler.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/infrastructure/src/main/java/com/curso/hexagonal/infrastructure/adapters/in/rest/GlobalExceptionHandler.java), capturamos las excepciones de dominio y las transformamos en respuestas semánticas enriquecidas:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    public ProblemDetail handleOrderNotFound(OrderNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Pedido No Encontrado");
        problem.setType(URI.create("https://api.curso-hexagonal.com/errors/order-not-found"));
        problem.setProperty("errorCode", ex.getErrorCode());
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(InvalidOrderStateException.class)
    public ProblemDetail handleInvalidOrderState(InvalidOrderStateException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Conflicto en Estado del Pedido");
        problem.setProperty("errorCode", ex.getErrorCode());
        return problem;
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail handleInsufficientStock(InsufficientStockException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        problem.setTitle("Stock Insuficiente");
        return problem;
    }
}
```

### Tabla de Traducción de Errores:
| Excepción de Dominio / Aplicación | Código HTTP | Título RFC 7807 |
| :--- | :--- | :--- |
| `OrderNotFoundException` | **404 Not Found** | Pedido No Encontrado |
| `InvalidValueException` | **400 Bad Request** | Valor o Invariante Inválida |
| `MethodArgumentNotValidException` | **400 Bad Request** | Error de Validación de Petición |
| `InvalidOrderStateException` | **409 Conflict** | Conflicto en Estado del Pedido |
| `InsufficientStockException` | **422 Unprocessable**| Stock Insuficiente |
| `PaymentFailedException` | **402 Payment Required**| Fallo en Pasarela de Pago |

---

## 5. Documentación Interactiva OpenAPI / Swagger UI

El proyecto incluye la dependencia `springdoc-openapi-starter-webmvc-ui`.  
Al ejecutar la aplicación, la documentación OpenAPI 3 se genera dinámicamente y puede consultarse en:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`
