# Curso Completo de Arquitectura Hexagonal y Java 21 con Spring Boot 3

> **Proyecto Empresarial de Referencia y Material Educativo Exhaustivo**  
> Aprende a construir sistemas de software desacoplados, mantenibles y de alto rendimiento utilizando **Arquitectura Hexagonal (Ports and Adapters)**, **Domain-Driven Design (DDD)** y las características más modernas de **Java 21** sobre **Spring Boot 3**.

---

## 📚 Índice de Módulos del Curso (`docs/`)

Este repositorio contiene un curso estructurado en 8 capítulos con explicaciones teóricas detalladas, diagramas arquitectónicos, análisis de antipatrones y código de referencia 100% probado:

1. 📖 **[Módulo 01: Fundamentos de Arquitectura Hexagonal y DDD](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-01-fundamentos.md)**  
   *Origen histórico de Alistair Cockburn, metáfora de puertos y adaptadores, C4 Model y antipatrones destructivos (Anemic Domain Model, fugas de Spring).*
2. 💎 **[Módulo 02: Modelado del Dominio Puro con Java 21](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-02-dominio-puro.md)**  
   *Dominio 100% aislado (0 dependencias), Value Objects inmutables con `record`, máquinas de estado con `sealed interface` y Pattern Matching exhaustivo.*
3. ⚙️ **[Módulo 03: Puertos y Casos de Uso (Capa de Aplicación)](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-03-capa-aplicacion.md)**  
   *Puertos de entrada (Driving) y de salida (Driven), orquestación de casos de uso sin anotaciones de Spring, y DTOs de comando y respuesta.*
4. 🔌 **[Módulo 04: Adaptadores Secundarios (Driven) y Persistencia Dual](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-04-adaptadores-secundarios.md)**  
   *Persistencia dual (InMemory vs Spring Data JPA + PostgreSQL), mapeadores de entidad, migraciones con Flyway y llamadas con `RestClient` sobre Virtual Threads.*
5. 🌐 **[Módulo 05: Adaptadores Primarios (Driving) y Exposición REST](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-05-adaptadores-primarios.md)**  
   *Controladores Spring MVC desacoplados, Bean Validation en la frontera, errores estandarizados RFC 7807 (`ProblemDetail`) y OpenAPI Swagger.*
6. 🚀 **[Módulo 06: Inyección de Dependencias, Configuración y Virtual Threads](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-06-configuracion-y-virtual-threads.md)**  
   *Ensamblador `bootloader`, cableado mediante `BeanConfiguration`, perfiles `dev`/`prod` y concurrencia masiva con Project Loom.*
7. 🛡️ **[Módulo 07: Estrategia de Testing y Verificación Arquitectónica con ArchUnit](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-07-estrategia-testing.md)**  
   *Pirámide de pruebas, tests unitarios en milisegundos sin mocks, tests de integración y validación formal de arquitectura con ArchUnit.*
8. 🧪 **[Módulo 08: Laboratorios Prácticos y Retos de Extensión (Labs)](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/docs/modulo-08-laboratorios-practicos.md)**  
   *Retos guiados paso a paso: cupones de descuento, notificaciones por correo y reembolsos con soluciones completas.*

---

## 🏛️ Arquitectura del Sistema

```mermaid
graph TD
    subgraph Adaptadores_Primarios["Adaptadores Primarios (Driving)"]
        REST["REST API Controller<br/>/api/v1/orders"]
        HTTP_CLIENT["requests.http"]
    end

    subgraph Hexagono["NÚCLEO DE LA APLICACIÓN"]
        subgraph Ports_In["Puertos de Entrada (Inbound)"]
            UC1["CreateOrderUseCase"]
            UC2["ProcessOrderPaymentUseCase"]
            UC3["GetOrderUseCase"]
            UC4["CancelOrderUseCase"]
        end

        subgraph Core["Dominio Puro (Java 21)"]
            AGG["Order (Aggregate Root)"]
            VO["Value Objects (Money, OrderId, SKU)"]
            STATE["Sealed OrderStatus (Pattern Matching)"]
            EVENTS["DomainEvent"]
        end

        subgraph Ports_Out["Puertos de Salida (Outbound)"]
            REPO_PORT["OrderRepositoryPort"]
            INV_PORT["InventoryPort"]
            PAY_PORT["PaymentGatewayPort"]
            PUB_PORT["DomainEventPublisherPort"]
        end
    end

    subgraph Adaptadores_Secundarios["Adaptadores Secundarios (Driven)"]
        JPA_ADAPTER["JpaOrderRepositoryAdapter<br/>PostgreSQL 16 + Flyway"]
        INMEM_ADAPTER["InMemoryOrderRepositoryAdapter<br/>ConcurrentHashMap"]
        INV_ADAPTER["MockInventoryAdapter"]
        STRIPE_ADAPTER["StripeMockPaymentGatewayAdapter<br/>RestClient + Virtual Threads"]
        EVT_ADAPTER["SpringDomainEventPublisherAdapter"]
    end

    REST --> UC1
    REST --> UC2
    REST --> UC3
    REST --> UC4
    HTTP_CLIENT -.-> REST

    UC1 --> AGG
    UC2 --> AGG
    UC3 --> REPO_PORT
    UC4 --> AGG

    AGG --> REPO_PORT
    AGG --> INV_PORT
    AGG --> PAY_PORT
    AGG --> PUB_PORT

    REPO_PORT -.->|Perfil prod| JPA_ADAPTER
    REPO_PORT -.->|Perfil dev| INMEM_ADAPTER
    INV_PORT -.-> INV_ADAPTER
    PAY_PORT -.-> STRIPE_ADAPTER
    PUB_PORT -.-> EVT_ADAPTER
```

---

## 📦 Estructura Multi-Módulo Maven

Para forzar el aislamiento en tiempo de compilación, el proyecto está dividido en cuatro módulos Maven:

```
silly-chandrasekhar/
├── pom.xml                               # Parent POM (Java 21, Spring Boot 3.3.4, BOM)
├── mvnw / mvnw.cmd                       # Maven Wrapper integrado
├── domain/                               # Módulo 1: Dominio 100% puro (0 dependencias)
│   ├── model/                            # Agregados y Entidades (Order, OrderItem, Customer)
│   ├── valueobjects/                     # Records (Money, OrderId, Quantity, ProductSku, Email)
│   ├── status/                           # Sealed Interface OrderStatus
│   ├── events/                           # Sealed Interface DomainEvent
│   └── exceptions/                       # Excepciones de negocio (DomainException)
├── application/                          # Módulo 2: Casos de uso y Puertos (solo depende de domain)
│   ├── ports/in/                         # Puertos de Entrada (Use Cases)
│   ├── ports/out/                        # Puertos de Salida (Contratos de repositorios y pasarelas)
│   ├── service/                          # Implementaciones POJO de casos de uso
│   └── dto/                              # Commands y Responses inmutables (records)
├── infrastructure/                       # Módulo 3: Adaptadores de Infraestructura (Spring Boot, JPA, RestClient)
│   ├── adapters/in/rest/                 # OrderRestController, DTOs de request, ProblemDetail
│   └── adapters/out/                     # Adaptadores JPA, InMemory, RestClient y Eventos
├── bootloader/                           # Módulo 4: Ensamblado, Configuración y ArchUnit
│   ├── HexagonalApplication.java         # @SpringBootApplication
│   ├── config/BeanConfiguration.java     # IoC wiring explícito sin @Service en application
│   └── test/architecture/                # Pruebas automatizadas con ArchUnit
├── docs/                                 # 8 Módulos de formación teórica y práctica
├── docker-compose.yml                    # PostgreSQL 16 para perfil de producción
└── requests.http                         # Colección lista para ejecutar peticiones HTTP
```

---

## ⚡ Guía de Inicio Rápido (Quickstart)

### 1. Requisitos Previos
- **Java 21** o superior instalado (`java -version`).
- Git.
- Docker & Docker Compose (opcional, solo para ejecutar con PostgreSQL real).

### 2. Ejecutar la Suite Completa de Tests
Compila todos los módulos, ejecuta las pruebas de dominio, casos de uso, integración y **las reglas de ArchUnit**:

```bash
./mvnw clean test
```

### 3. Levantar la Aplicación en Modo Desarrollo (`dev`)
Inicia el microservicio en **menos de 2 segundos** utilizando persistencia en memoria y Virtual Threads:

```bash
./mvnw spring-boot:run -pl bootloader -Dspring-boot.run.profiles=dev
```

### 4. Probar los Endpoints con `requests.http`
Abre el archivo [requests.http](file:///Users/pauloespinoza/Documents/antigravity/silly-chandrasekhar/requests.http) desde IntelliJ IDEA, VS Code o Cursor para interactuar con la API:
- **Crear pedido**: `POST http://localhost:8080/api/v1/orders`
- **Consultar pedido**: `GET http://localhost:8080/api/v1/orders/{orderId}`
- **Pagar pedido**: `POST http://localhost:8080/api/v1/orders/{orderId}/pay`
- **Documentación Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **Métricas de salud (Actuator)**: `http://localhost:8080/actuator/health`

### 5. Levantar en Modo Producción con PostgreSQL 16 (`prod`)
Para ejecutar contra una base de datos relacional real con migraciones Flyway automáticas:

```bash
# 1. Iniciar PostgreSQL 16
docker compose up -d

# 2. Iniciar la aplicación con perfil prod
./mvnw spring-boot:run -pl bootloader -Dspring-boot.run.profiles=prod
```

---

## 🌟 Características Clave de Java 21 Destacadas

- **Records**: Utilizados para Value Objects inmutables con validación en constructores compactos (`Money`, `OrderId`, `ProductSku`, `Email`) y DTOs de comando y respuesta.
- **Sealed Interfaces**: Modelado algebraico exhaustivo de estados (`OrderStatus`) y eventos de dominio (`DomainEvent`), garantizando seguridad de tipos en tiempo de compilación.
- **Pattern Matching para `switch`**: Transiciones de estado limpias y seguras sin `if/else` dispersos.
- **Virtual Threads (Project Loom)**: Activados globalmente con `spring.threads.virtual.enabled: true` para atender miles de peticiones simultáneas con I/O bloqueante sin agotar hilos del sistema operativo.
