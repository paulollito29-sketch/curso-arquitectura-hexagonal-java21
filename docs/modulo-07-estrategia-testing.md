# Módulo 07: Estrategia de Testing y Verificación Arquitectónica con ArchUnit

Uno de los mayores beneficios de la Arquitectura Hexagonal es su **capacidad inigualable para ser testeada**. En este módulo analizamos la pirámide de pruebas aplicada a puertos y adaptadores, y cómo garantizar matemáticamente que las reglas arquitectónicas se respeten mediante **ArchUnit**.

---

## 1. La Pirámide de Pruebas en Arquitectura Hexagonal

```
            / \
           /   \         Tests End-to-End (OrderLifecycleIntegrationTest)
          / E2E \        -> Levanta Spring Boot Test, verifica HTTP real
         /-------\
        /  Integ. \      Tests de Adaptadores (OrderRestControllerTest, JPA)
       /  Adapters \     -> Verifican serialización JSON, Bean Validation, SQL
      /-------------\
     /  Casos de Uso \   Tests de Aplicación (CreateOrderServiceTest)
    /   (Application) \  -> Verifican orquestación con dobles InMemory (sin Spring)
   /-------------------\
  /   Dominio Puro      \ Tests Unitarios de Entidades y Value Objects (OrderTest, MoneyTest)
 /      (Domain)         \-> Cero mocks, validación de invariantes en microsegundos
/-------------------------\
```

---

## 2. Nivel 1: Tests Unitarios de Dominio (Sin Mocks)

En [domain/src/test/java/com/curso/hexagonal/domain/model/OrderTest.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/domain/src/test/java/com/curso/hexagonal/domain/model/OrderTest.java):

```java
@Test
void shouldTransitionToPaidSuccessfully() {
    Order order = Order.create(
        OrderId.random(),
        CustomerId.random(),
        List.of(new OrderItem(ProductSku.of("KEY-01"), "Teclado", Money.usd(100.00), Quantity.of(1)))
    );

    order.markAsPaid("TX-STRIPE-998877");

    assertThat(order.getStatus()).isInstanceOf(OrderStatus.Paid.class);
    assertThat(order.pullDomainEvents()).hasSize(2); // OrderCreatedEvent + OrderPaidEvent
}
```

### Características:
- **Velocidad**: Se ejecutan en 1 a 5 milisegundos.
- **Robustez**: Al no utilizar mocks de librerías como Mockito, no simulan comportamientos artificiales; prueban el código real.

---

## 3. Nivel 2: Tests de Casos de Uso con Adaptadores InMemory

En [application/src/test/java/com/curso/hexagonal/application/service/CreateOrderServiceTest.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/application/src/test/java/com/curso/hexagonal/application/service/CreateOrderServiceTest.java):

En lugar de crear mocks complejos con `Mockito.when(...).thenReturn(...)`, creamos implementaciones mínimas de los puertos en memoria (`InMemoryOrderRepository`, `StubInventoryPort`, `SpyEventPublisher`):

```java
@Test
void shouldCreateOrderSuccessfully() {
    CreateOrderCommand command = new CreateOrderCommand(...);

    OrderResponse response = createOrderService.execute(command);

    assertThat(response.statusCode()).isEqualTo("PENDING_PAYMENT");
    assertThat(orderRepository.findById(OrderId.of(response.orderId()))).isPresent();
    assertThat(eventPublisher.publishedEvents).hasSize(1);
}
```

---

## 4. Nivel 3: Pruebas de Arquitectura con ArchUnit

El problema más común en los proyectos a largo plazo es la **erosión arquitectónica**: con el tiempo y la rotación de desarrolladores, alguien importa una clase de Spring en el Dominio o llama a un repositorio JPA directamente desde el controlador.

Para erradicar este problema, utilizamos **ArchUnit**.

En [HexagonalArchitectureTest.java](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/bootloader/src/test/java/com/curso/hexagonal/bootloader/architecture/HexagonalArchitectureTest.java):

```java
@AnalyzeClasses(packages = "com.curso.hexagonal", importOptions = {ImportOption.DoNotIncludeTests.class})
public class HexagonalArchitectureTest {

    @ArchTest
    public static final ArchRule domainMustNotDependOnSpring =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..")
            .because("El Dominio debe ser completamente agnóstico del framework Spring.");

    @ArchTest
    public static final ArchRule domainMustNotDependOnJpa =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..")
            .because("El Dominio no debe acoplarse a tecnologías de persistencia.");

    @ArchTest
    public static final ArchRule applicationMustNotDependOnInfrastructure =
        noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..")
            .because("La Capa de Aplicación interactúa mediante Puertos, nunca llamando a Adaptadores directamente.");
}
```

### ¿Qué ocurre si alguien viola una regla?
Si un desarrollador agrega `@Service` a `CreateOrderService` o usa `@Entity` en `Order`, el comando `./mvnw test` **falla inmediatamente la compilación con un mensaje explicativo**. ¡Es una barrera de calidad infalible en pipelines de CI/CD!
