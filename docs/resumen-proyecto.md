# Resumen del proyecto: consulta de historial de transacciones

## Propósito

Este proyecto implementa una API REST de solo lectura para que una persona autenticada consulte su propio historial de transacciones, paginado y ordenado. La identidad se toma del principal autenticado, no de un `userId` enviado por el cliente.

La aplicación es una demo Java 17 y Spring Boot 3. Guarda los datos en memoria con `ConcurrentHashMap`; no usa base de datos. Por eso, los datos semilla se vuelven a cargar al iniciar y cualquier dato en memoria desaparece al detener el proceso.

## Ejemplo de consulta

```http
GET /api/v1/transactions?page=0&size=20
Authorization: Bearer <token>
```

`page` empieza en 0 y por defecto vale 0. `size` por defecto vale 20 y admite valores de 1 a 100. La respuesta exitosa contiene:

```json
{
  "transactions": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

Las transacciones se ordenan por fecha descendente y, en fechas iguales, por identificador público ascendente. Los montos usan `BigDecimal`. El DTO público contiene la cuenta enmascarada y no incluye el usuario ni un identificador interno.

## Capas y responsabilidades

| Clase o archivo | Responsabilidad |
|---|---|
| [`DemoApplication.java`](../src/main/java/com/example/demo/DemoApplication.java) | Punto de entrada Spring Boot; habilita el escaneo de propiedades de configuración y desactiva el usuario/contraseña de seguridad automática de Spring. |
| [`TransactionController.java`](../src/main/java/com/example/demo/transactions/controller/TransactionController.java) | Expone el endpoint, obtiene el principal, aplica los valores por defecto y valida los rangos de paginación. |
| [`TransactionHistoryService.java`](../src/main/java/com/example/demo/transactions/service/TransactionHistoryService.java) | Calcula la porción de historial que corresponde a la página y crea los metadatos. |
| [`InMemoryTransactionRepository.java`](../src/main/java/com/example/demo/transactions/repository/InMemoryTransactionRepository.java) | Mantiene historiales por usuario en un `ConcurrentHashMap`, ordena y publica listas inmutables. |
| [`Transaction.java`](../src/main/java/com/example/demo/transactions/domain/Transaction.java) | Record de dominio: monto, fecha, moneda, tipo, estado, descripción y cuenta enmascarada; valida varios campos al construirse. |
| [`TransactionResponse.java`](../src/main/java/com/example/demo/transactions/dto/TransactionResponse.java) | Convierte una transacción de dominio a los campos que se permiten en la respuesta. |
| [`TransactionPageResponse.java`](../src/main/java/com/example/demo/transactions/dto/TransactionPageResponse.java) | Representa la página y copia la lista para que sea inmutable. |
| [`TransactionSeedConfiguration.java`](../src/main/java/com/example/demo/transactions/config/TransactionSeedConfiguration.java) | Carga los datos demo al iniciar: Alice, Bob, usuario vacío y usuario sin permiso. |
| [`DemoAuthProperties.java`](../src/main/java/com/example/demo/transactions/config/DemoAuthProperties.java) | Recibe de `application.yml` los tokens configurados por entorno, usuarios y permisos. |
| [`DemoBearerTokenAuthenticationFilter.java`](../src/main/java/com/example/demo/transactions/config/DemoBearerTokenAuthenticationFilter.java) | Comprueba el encabezado Bearer y crea la identidad autenticada para tokens conocidos. |
| [`TransactionSecurityConfiguration.java`](../src/main/java/com/example/demo/transactions/config/TransactionSecurityConfiguration.java) | Configura la API sin sesión y exige `TRANSACTIONS_READ`; da formato común a respuestas 401 y 403. |
| [`ApiExceptionHandler.java`](../src/main/java/com/example/demo/transactions/controller/ApiExceptionHandler.java) | Convierte errores del controlador y de conversión de parámetros en respuestas JSON comunes. |
| [`ApiErrorResponse.java`](../src/main/java/com/example/demo/transactions/dto/ApiErrorResponse.java) | Record del sobre `error.code` y `error.message`. |

## Errores HTTP principales

| Situación | HTTP | Código |
|---|---:|---|
| `page` o `size` no numérico o decimal | 400 | `VALIDATION_ERROR` |
| `page` negativo o `size` fuera de 1–100 | 400 | `VALIDATION_ERROR` |
| Falta el token o el Bearer es inválido | 401 | `UNAUTHORIZED` |
| Token válido, pero sin `TRANSACTIONS_READ` | 403 | `FORBIDDEN` |
| Error inesperado dentro del procesamiento MVC | 500 | `INTERNAL_ERROR` |

Las páginas válidas que exceden el historial no son errores: devuelven una lista vacía con totales reales. Un historial vacío también es un resultado 200, con cero elementos y cero páginas.

## Seguridad y alcance de la demo

Los tokens Bearer locales son una facilidad de demo configurada por variables de entorno. No validan JWT, firma, expiración ni identidad con un proveedor externo; **no deben usarse como autenticación de producción**. El token de usuario restringido es válido, pero su lista de permisos no contiene `TRANSACTIONS_READ`.

No hay endpoints para crear, editar o eliminar transacciones, ni filtros o exportación. La colección Postman importable está en [`transaction-history.postman_collection.json`](../specs/001-view-transaction-history/postman/transaction-history.postman_collection.json); los pasos para iniciar la aplicación están en [`quickstart.md`](../specs/001-view-transaction-history/quickstart.md).

## Pruebas

La suite tiene 22 pruebas JUnit 5. Mockito se usa en las pruebas unitarias del servicio; las pruebas MVC cubren paginación, acceso, aislamiento, errores y resultados vacíos. También se mide el p95 de 100 consultas MockMvc contra 10 000 transacciones semilla. La suite se ejecuta con:

```powershell
.\mvnw.cmd clean test
```

## Documentos de diseño

La especificación funcional es [`spec.md`](../specs/001-view-transaction-history/spec.md); el modelo de campos está en [`data-model.md`](../specs/001-view-transaction-history/data-model.md), y la lista de tareas ejecutadas en [`tasks.md`](../specs/001-view-transaction-history/tasks.md).

