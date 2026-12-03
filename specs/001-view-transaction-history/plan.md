# Implementation Plan: Transaction History Query

**Branch**: `001-view-transaction-history` | **Date**: 2026-12-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification in `spec.md`

## Summary

Exponer una consulta paginada de solo lectura para el historial del usuario autenticado. El demo usa autenticación Bearer local configurable por variables de entorno; la identidad proviene exclusivamente del principal autenticado. El repositorio en memoria busca por propietario y entrega una lista inmutable ordenada por fecha descendente y, en empate, identificador público ascendente. La API usa DTOs record, errores en un sobre común y una colección Postman configurable.

## Technical Context

**Language/Version**: Java 17

**Primary Dependencies**: Spring Boot 3.x, Spring MVC, Jackson, Spring Security y validación. Maven Wrapper se usa porque el repositorio no contiene archivos de construcción. El proveedor Bearer incluido es solo para demo y recibe tokens desde variables de entorno; no sustituye autenticación de producción.

**Storage**: `ConcurrentHashMap<AuthenticatedUserId, List<Transaction>>`, con listas inmutables cargadas al iniciar. Sin base de datos ni persistencia externa.

**Testing**: JUnit 5 y Mockito para pruebas unitarias; pruebas de controlador con soporte de pruebas de Spring y comprobación manual mediante la colección Postman.

**Target Platform**: Servicio web en JVM 17, orientado al entorno demo local. El hosting no está especificado.

**Project Type**: Servicio web REST.

**Performance Goals**: Para hasta 10 000 transacciones por usuario, al menos el 95% de las consultas de página completa resultados en menos de 2 segundos, conforme a SC-007.

**Constraints**: Capas Controller, Service y Repository; DTOs como Java records; `BigDecimal` para montos; datos semilla cargados al iniciar; solo lectura; `page` desde 0 y `size` de 1 a 100; no exponer identidad del propietario ni cuenta sin enmascarar.

**Scale/Scope**: Hasta 10 000 transacciones por usuario para el objetivo de rendimiento; tamaño de página predeterminado 20 y máximo 100. No incluye filtros, exportación ni operaciones de escritura.

## Constitution Check

**Antes de Phase 0**

- Persistencia: PASS — el repositorio propuesto mantiene los datos en `ConcurrentHashMap`; no se usa base de datos.
- Capas y DTO: PASS — Controller, Service y Repository; los DTO de petición/respuesta son records.
- Montos: PASS — monto representado con `BigDecimal`, sin conversión a `float` o `double`.
- Pruebas: PASS — la implementación deberá añadir pruebas de negocio con JUnit 5 y Mockito antes de integrar cambios.
- Plataforma: PASS — Java 17 y Spring Boot 3.x.
- Calidad: PASS — los cambios de comportamiento tienen pruebas y la revisión contrasta los requisitos de privacidad y paginación.

**Gate**: PASS. No se detectan desviaciones de la constitución.

**Después de Phase 1**: PASS — el contrato, el modelo y la guía de validación mantienen las mismas restricciones; no se propone persistencia externa ni una cuarta capa de negocio.

## Project Structure

### Documentation (this feature)

```text
specs/001-view-transaction-history/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── transactions-api.yaml
├── postman/
│   └── transaction-history.postman_collection.json
└── checklists/
    └── requirements.md
```

### Source Code (repository root)

```text
pom.xml
mvnw
mvnw.cmd
src/
├── main/
│   ├── java/com/example/demo/transactions/
│   │   ├── controller/
│   │   │   ├── TransactionController.java
│   │   │   └── ApiExceptionHandler.java
│   │   ├── service/
│   │   │   └── TransactionHistoryService.java
│   │   ├── repository/
│   │   │   └── InMemoryTransactionRepository.java
│   │   ├── domain/
│   │   │   └── Transaction.java
│   │   ├── dto/
│   │   │   ├── TransactionResponse.java
│   │   │   ├── TransactionPageResponse.java
│   │   │   └── ApiErrorResponse.java
│   │   └── config/
│   │       ├── DemoAuthProperties.java
│   │       ├── DemoBearerTokenAuthenticationFilter.java
│   │       ├── TransactionSecurityConfiguration.java
│   │       └── TransactionSeedConfiguration.java
│   └── resources/
│       └── application.yml
│   └── resources/
└── test/
    └── java/com/example/demo/transactions/
        ├── controller/TransactionControllerTest.java
        ├── controller/TransactionIsolationTest.java
        ├── controller/TransactionAuthorizationTest.java
        ├── controller/TransactionPaginationValidationTest.java
        ├── controller/TransactionPaginationPerformanceTest.java
        ├── service/TransactionEmptyPageTest.java
        ├── service/TransactionHistoryServiceTest.java
        └── repository/InMemoryTransactionRepositoryTest.java
```

**Structure Decision**: Un solo servicio Spring Boot con el paquete de funcionalidad organizado en las tres capas exigidas. `domain`, `dto` y `config` son paquetes de tipos/configuración, no capas adicionales. El `ApiExceptionHandler` pertenece al borde Controller. El proveedor Bearer de demo solo convierte tokens configurados por entorno en principales y permisos, sin credenciales predeterminadas en el código. `com.example.demo` y Maven Wrapper son la estructura del demo.
