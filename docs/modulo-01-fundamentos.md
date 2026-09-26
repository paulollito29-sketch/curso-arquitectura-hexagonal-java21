# Módulo 01: Fundamentos de Arquitectura Hexagonal y DDD

Bienvenido al primer módulo del **Curso de Arquitectura Hexagonal con Java 21 y Spring Boot 3**. En este capítulo sentaremos las bases conceptuales, históricas y arquitectónicas que diferencian una arquitectura limpia y desacoplada de los diseños monolíticos tradicionales.

---

## 1. El Origen: Por qué Alistair Cockburn creó "Ports and Adapters"

A principios de los años 2000, los sistemas de software empresariales sufrían de un problema recurrente: **la fuga de detalles técnicos dentro de la lógica de negocio**. 

Los desarrolladores construían aplicaciones en capas tradicionales:
```
[ Capa de Presentación (UI / Controladores) ]
                     ↓
[ Capa de Negocio / Servicio ]
                     ↓
[ Capa de Acceso a Datos (DAO / Repositorios SQL) ]
```

A primera vista parecía ordenado, pero en la práctica:
1. **La base de datos dominaba el diseño (Database-Driven Design)**: Primero se diseñaban las tablas SQL y luego se creaban clases que reflejaban esas tablas. La lógica de negocio quedaba relegada a meros "scripts de transacción" con getters y setters anémicos.
2. **Imposibilidad de cambiar tecnología**: Cambiar de base de datos relacional a NoSQL o probar el sistema sin levantar una base de datos real requería semanas de refactorización.
3. **Dificultad extrema para testear**: Para verificar si una regla de descuento funcionaba, era necesario inicializar servidores web, bases de datos o simular docenas de capas con mocks frágiles.

En 2005, el ingeniero de software **Alistair Cockburn** propuso un cambio de paradigma radical: **La Arquitectura Hexagonal** (conocida formalmente como **Ports and Adapters**).

> **Principio de Alistair Cockburn**:  
> *"Permitir que una aplicación sea ejecutada indistintamente por usuarios humanos, otros programas, pruebas automatizadas o scripts batch, y que sea desarrollada y probada en aislamiento de sus dispositivos de ejecución eventuales y bases de datos."*

---

## 2. La Metáfora Geométrica: El Hexágono

¿Por qué un hexágono?  
Alistair Cockburn aclaró que el número de lados no tiene un significado mágico. Un círculo o un octógono habrían funcionado igual. La razón de elegir un polígono con múltiples lados fue **romper la visión unidimensional de arriba hacia abajo (capas)** y permitir que múltiples interfaces y adaptadores interactúen con el núcleo.

```mermaid
graph TD
    subgraph Exterior_Entrada["Mundo Exterior: Conduce la aplicación (Driving / Primary)"]
        REST[Controlador REST HTTP]
        CLI[Comando de Terminal / Script]
        TESTS[Tests Automatizados E2E]
    end

    subgraph Hexagono["NÚCLEO DE LA APLICACIÓN"]
        subgraph PortsIn["Puertos de Entrada (Inbound / Driving)"]
            UC1[CreateOrderUseCase]
            UC2[ProcessPaymentUseCase]
        end

        subgraph Core["Dominio Puro y Servicios"]
            DOM[Entidades, Value Objects e Invariantes]
        end

        subgraph PortsOut["Puertos de Salida (Outbound / Driven)"]
            REP_PORT[OrderRepositoryPort]
            PAY_PORT[PaymentGatewayPort]
            EVT_PORT[DomainEventPublisherPort]
        end
    end

    subgraph Exterior_Salida["Mundo Exterior: Es conducido (Driven / Secondary)"]
        POSTGRES[(PostgreSQL / JPA)]
        INMEM[(InMemory Storage)]
        STRIPE[Pasarela de Pago Stripe]
        BROKER[Message Broker / Kafka]
    end

    REST -->|Llama a| UC1
    CLI -->|Llama a| UC1
    TESTS -->|Llama a| UC2

    UC1 --> DOM
    UC2 --> DOM

    DOM --> REP_PORT
    DOM --> PAY_PORT
    DOM --> EVT_PORT

    REP_PORT -.->|Implementado por| POSTGRES
    REP_PORT -.->|Implementado por| INMEM
    PAY_PORT -.->|Implementado por| STRIPE
    EVT_PORT -.->|Implementado por| BROKER
```

---

## 3. Puertos vs. Adaptadores: La Distinción Fundamental

### A. ¿Qué es un Puerto?
Un **Puerto** es una **interfaz Java pura** que define un contrato de comunicación. Representa una frontera del hexágono. Los puertos pertenecen al interior de la aplicación.

Existen dos tipos de puertos:
1. **Puerto de Entrada (Inbound Port / Driving Port)**:
   - Define **qué puede hacer** el mundo exterior con nuestra aplicación.
   - Son los casos de uso: `CreateOrderUseCase`, `ProcessOrderPaymentUseCase`, `GetOrderUseCase`.
   - La aplicación implementa este puerto; los adaptadores primarios lo consumen.
2. **Puerto de Salida (Outbound Port / Driven Port)**:
   - Define **qué necesita** nuestra aplicación del mundo exterior para cumplir su misión.
   - Son contratos de infraestructura: `OrderRepositoryPort`, `PaymentGatewayPort`, `InventoryPort`.
   - La aplicación define la interfaz; los adaptadores secundarios la implementan.

### B. ¿Qué es un Adaptador?
Un **Adaptador** es un componente de software que traduce el protocolo o formato del mundo exterior al contrato definido por el puerto (o viceversa). Los adaptadores viven **fuera** del hexágono.

1. **Adaptador Primario (Driving Adapter)**:
   - Inicia la conversación (conduce el sistema).
   - Ejemplos: `OrderRestController` (traduce HTTP JSON a `CreateOrderCommand` y llama al puerto de entrada), un consumidor de Kafka, o un comando CLI.
2. **Adaptador Secundario (Driven Adapter)**:
   - Es invocado por la aplicación (reacciona a solicitudes).
   - Ejemplos: `JpaOrderRepositoryAdapter` (implementa `OrderRepositoryPort` usando Spring Data JPA y Hibernate), `InMemoryOrderRepositoryAdapter` (usa un `ConcurrentHashMap`), `StripeMockPaymentGatewayAdapter` (usa `RestClient` para llamar a la API de Stripe).

---

## 4. Antipatrones Destructivos Comunes

Para comprender la Arquitectura Hexagonal en profundidad, es fundamental reconocer los antipatrones que destruyen la mantenibilidad:

### Antipatrón 1: El Modelo de Dominio Anémico (*Anemic Domain Model*)
- **Síntoma**: Clases de dominio que solo contienen propiedades privadas y `getters`/`setters` públicos sin ninguna regla de validación ni comportamiento. Toda la lógica se desparrama en servicios gigantescos de 2000 líneas llenos de `if`.
- **Solución Hexagonal**: El agregado `Order` contiene y defiende sus propias invariantes. No se puede instanciar un pedido en un estado inconsistente. Las transiciones de estado ocurren mediante métodos de negocio (`order.markAsPaid(txId)`), no mediante `order.setStatus("PAID")`.

### Antipatrón 2: Contaminación Tecnológica del Dominio
- **Síntoma**: Anotaciones `@Entity`, `@Table`, `@Column`, `@JsonIgnore`, `@Autowired` dentro de las clases de negocio.
- **Consecuencia**: El modelo de negocio queda atado al ciclo de vida de Hibernate, problemas con proxies, transacciones perezosas (LazyInitializationException) y dependencia de librerías externas.
- **Solución Hexagonal**: El módulo `domain` tiene **0 dependencias externas en su `pom.xml`**. La persistencia se modela en `infrastructure` con entidades JPA dedicadas (`OrderJpaEntity`) y mapeadores explícitos (`OrderEntityMapper`).

### Antipatrón 3: Puertos que Fugan Tipos de Infraestructura
- **Síntoma**: Un puerto como `OrderRepositoryPort` que recibe o retorna `org.springframework.data.domain.Pageable` o entidades `@Entity`.
- **Consecuencia**: La abstracción se rompe de inmediato; el hexágono queda acoplado al framework.
- **Solución Hexagonal**: Los puertos solo conocen tipos del Dominio (`Order`, `OrderId`) o DTOs nativos de Java (`record`).

---

## 5. El Modelo C4 Aplicado a Nuestra Arquitectura

El modelo C4 permite visualizar la arquitectura en diferentes niveles de zoom:

### Nivel 1: Contexto del Sistema
```
[ Cliente / Frontend ] ---> (HTTP REST / JSON) ---> [ Sistema de Gestión de Pedidos ] ---> [ Pasarela Stripe ]
                                                                     │
                                                                     ▼
                                                             [( PostgreSQL 16 )]
```

### Nivel 2: Contenedores
Dentro de nuestro repositorio:
- **Web API**: Spring Boot 3 con Java 21 sobre Virtual Threads (Puerto 8080).
- **Base de Datos**: PostgreSQL 16 ejecutándose en Docker (`docker-compose.yml`).

### Nivel 3: Componentes (Módulos Maven)
```mermaid
graph TD
    BOOT[bootloader: Spring Boot Starter & ArchUnit] --> INFRA[infrastructure: REST, JPA, RestClient]
    INFRA --> APP[application: Casos de Uso y Puertos]
    BOOT --> APP
    BOOT --> DOM[domain: Entidades, Value Objects, Eventos]
    INFRA --> DOM
    APP --> DOM
```

> **Regla Inquebrantable**:  
> Las flechas de dependencia **SIEMPRE apuntan hacia adentro**. `domain` no depende de nadie. `application` solo depende de `domain`. `infrastructure` depende de `domain` y `application`. `bootloader` ensambla todas las piezas.
