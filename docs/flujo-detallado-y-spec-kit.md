# Flujo detallado de autenticación y consulta

Esta guía sigue una petición desde que se configura el demo hasta que vuelve la respuesta HTTP. También explica qué artefactos generó el flujo de Spec Kit y cuál es su propósito.

## 1. Quién es quién en la demo

Los nombres Alice y Bob no son usuarios de una base de datos. Son claves incluidas en la configuración local y en el mapa en memoria. Cada token Bearer reconocido se traduce a una clave de usuario y una lista de permisos:

| Token de entorno | Clave de usuario resultante | Permiso | Datos semilla |
|---|---|---|---|
| `DEMO_TOKEN_ALICE` | `user-alice` | `TRANSACTIONS_READ` | 10 000 transacciones |
| `DEMO_TOKEN_BOB` | `user-bob` | `TRANSACTIONS_READ` | 3 transacciones |
| `DEMO_TOKEN_EMPTY` | `user-empty` | `TRANSACTIONS_READ` | Ninguna |
| `DEMO_TOKEN_NO_PERMISSION` | `user-restricted` | Ninguno | 1 transacción, pero no puede consultarla |

La correspondencia de tokens y permisos está en [`application.yml`](../src/main/resources/application.yml); la estructura que recibe esos valores es [`DemoAuthProperties.java`](../src/main/java/com/example/demo/transactions/config/DemoAuthProperties.java). Los tokens deben ser no vacíos y únicos. Se deben generar como valores temporales para la demo, mantenerlos en el entorno local y copiarlos a Postman; no son credenciales reales.

En las pruebas se usa una configuración aparte con tokens fijos de prueba en [`src/test/resources/application.yml`](../src/test/resources/application.yml). Esos valores no son los tokens que se generan para ejecutar la aplicación manualmente.

## 2. Qué ocurre al arrancar Spring Boot

1. [`DemoApplication.java`](../src/main/java/com/example/demo/DemoApplication.java) llama a `SpringApplication.run(...)`.
2. `@ConfigurationPropertiesScan` permite que Spring lea `DemoAuthProperties` con prefijo `demo.auth`.
3. Spring carga `DEMO_TOKEN_ALICE`, `DEMO_TOKEN_BOB`, `DEMO_TOKEN_EMPTY` y `DEMO_TOKEN_NO_PERMISSION` desde las variables de entorno y las coloca en las propiedades correspondientes de [`application.yml`](../src/main/resources/application.yml). Si no están definidas, ese archivo les asigna una cadena vacía; la configuración de autenticación requiere valores no vacíos.
4. Se construye el filtro Bearer. Comprueba que los tokens configurados no se repitan. La aplicación no tiene usuario y contraseña de Spring generados automáticamente.
5. [`TransactionSeedConfiguration.java`](../src/main/java/com/example/demo/transactions/config/TransactionSeedConfiguration.java) crea los datos demo y llama a `repository.initialize(...)`.
6. El repositorio ordena las listas y las guarda por clave de usuario. Ya iniciado el servicio, las solicitudes leen esos valores; no se consulta ni modifica una base de datos.

## 3. Entra una solicitud HTTP

Supongamos que Postman envía:

```http
GET /api/v1/transactions?page=0&size=20
Authorization: Bearer <valor-de-DEMO_TOKEN_ALICE>
```

La solicitud atraviesa primero la cadena de filtros de Spring Security. El controlador todavía no ha sido invocado.

### 3.1 El filtro lee `Authorization`

[`DemoBearerTokenAuthenticationFilter.java`](../src/main/java/com/example/demo/transactions/config/DemoBearerTokenAuthenticationFilter.java) consulta el encabezado `Authorization`.

- **No existe el encabezado:** el filtro deja continuar la solicitud sin crear una identidad. Después, la regla de seguridad del endpoint observa que no hay un usuario autorizado y produce `401`.
- **El esquema no comienza con `Bearer `, el valor está vacío o no coincide con ningún token configurado:** el propio filtro invoca el `AuthenticationEntryPoint`; la respuesta es `401`.
- **El token coincide:** el filtro lo asocia al objeto de configuración que contiene el usuario y los permisos.

Para comparar valores, el filtro calcula SHA-256 del token recibido y de cada token configurado, y compara los hashes con `MessageDigest.isEqual`. Eso no convierte este proveedor local en autenticación de producción: los tokens siguen siendo valores estáticos definidos para la demo, sin JWT, firma ni expiración.

### 3.2 Se crea la identidad autenticada

Para el token de Alice, la configuración asociada dice:

```text
token = valor de DEMO_TOKEN_ALICE
userId = user-alice
authorities = [TRANSACTIONS_READ]
```

El filtro crea un `UsernamePasswordAuthenticationToken` cuyo principal es `user-alice` y cuya autoridad es `TRANSACTIONS_READ`. Después coloca esa autenticación en `SecurityContextHolder`. Ese contexto es la fuente confiable de identidad durante la solicitud.

El token no se convierte en el propietario del historial; solamente permite resolver la identidad. El propietario que se utiliza en la búsqueda es `user-alice`.

### 3.3 Spring Security comprueba el permiso

[`TransactionSecurityConfiguration.java`](../src/main/java/com/example/demo/transactions/config/TransactionSecurityConfiguration.java) configura una API sin sesión (`STATELESS`) y exige `TRANSACTIONS_READ` para `GET /api/v1/transactions`.

- Alice y Bob pasan esta comprobación.
- El usuario vacío también pasa: no tener transacciones no significa no tener permiso.
- `user-restricted` tiene un token reconocido, pero carece de la autoridad; su solicitud se detiene aquí con `403`. El controlador, el servicio y el repositorio no llegan a procesarla.

Las respuestas de seguridad se escriben directamente en el filtro, porque este rechazo sucede antes de entrar al controlador:

```json
{"error":{"code":"UNAUTHORIZED","message":"..."}}
```

o:

```json
{"error":{"code":"FORBIDDEN","message":"..."}}
```

## 4. Controlador: identidad y paginación

Si la autenticación y los permisos pasan, Spring invoca [`TransactionController.java`](../src/main/java/com/example/demo/transactions/controller/TransactionController.java).

1. `@AuthenticationPrincipal String userId` recibe el principal que creó el filtro. Para Alice vale `user-alice`; para Bob, `user-bob`.
2. `@RequestParam(defaultValue = "0")` y `@RequestParam(defaultValue = "20")` aplican los valores por defecto si se omiten los parámetros.
3. Spring convierte los parámetros a `Integer`. Valores como `page=abc` o `size=1.5` fallan durante esa conversión y no llegan al servicio.
4. El controlador rechaza `page < 0` y `size < 1` o `size > 100` con `InvalidPaginationException`.
5. Llama a `historyService.getPage(userId, page, size)`.

El endpoint no declara un parámetro `userId`. Por tanto, si un cliente envía `?userId=user-bob`, ese valor no sustituye al principal. La llamada al servicio sigue usando la clave derivada del token.

## 5. Servicio y selección de página

[`TransactionHistoryService.java`](../src/main/java/com/example/demo/transactions/service/TransactionHistoryService.java) recibe la clave autenticada y pide el historial al repositorio:

```text
userId = user-alice
page = 0
size = 20
```

El servicio calcula el desplazamiento como `page * size`, usando `long` para evitar que la multiplicación se desborde fácilmente. Luego:

- si el desplazamiento está fuera del historial, la página es una lista vacía;
- si está dentro del historial, selecciona solo los elementos de esa página;
- transforma cada entidad `Transaction` en un `TransactionResponse`;
- calcula `totalElements` a partir del historial completo del usuario;
- calcula `totalPages` como el redondeo hacia arriba de `totalElements / size`, o cero si no hay elementos.

El tamaño máximo de 100 evita pedir páginas excesivas en una sola respuesta. Una página fuera del rango es válida: conserva la página solicitada y los totales, pero no contiene transacciones.

## 6. Repositorio y orden

[`InMemoryTransactionRepository.java`](../src/main/java/com/example/demo/transactions/repository/InMemoryTransactionRepository.java) mantiene un mapa:

```text
user-alice     -> lista de 10 000 transacciones
user-bob       -> lista de 3 transacciones
user-empty     -> lista vacía
user-restricted -> lista de 1 transacción
```

La clase guarda cada historial como una lista inmutable y ordena una sola vez cuando se inicializan las semillas:

1. `timestamp` descendente: más reciente primero.
2. `publicId` ascendente si dos timestamps son iguales.

Si la clave no aparece en el mapa, `findByUserId` retorna una lista vacía. Esta implementación es de consulta; no ofrece métodos de escritura para la funcionalidad.

### Semillas de Alice

La configuración genera 10 000 transacciones con identificadores `txn-alice-00000` hasta `txn-alice-09999`. La mayoría obtiene una marca de tiempo creciente. Los dos últimos índices comparten la misma marca temporal intencionalmente:

```text
txn-alice-09998 -> timestamp de índice 9998
txn-alice-09999 -> timestamp de índice 9998
```

Por la regla de desempate alfabético ascendente, `txn-alice-09998` aparece antes de `txn-alice-09999`. Esos registros ayudan a verificar que el orden sea determinista.

### Semillas de Bob y los demás

- Bob tiene tres transacciones diferentes a las de Alice; puede comprobarse que un token de Bob no devuelve `txn-alice-*`.
- `user-empty` está en el mapa con una lista vacía. Su solicitud autenticada da `200`, `totalElements: 0` y `totalPages: 0`.
- `user-restricted` sí tiene una transacción sembrada. Aun así, el filtro de permisos bloquea su solicitud antes de que pueda leerla.

## 7. Serialización de la respuesta

[`TransactionResponse.java`](../src/main/java/com/example/demo/transactions/dto/TransactionResponse.java) copia solamente los campos públicos: `publicId`, `timestamp`, `amount`, `currency`, `type`, `description`, `status` y `maskedAccount`. No tiene propiedades para el dueño ni para un identificador interno.

[`TransactionPageResponse.java`](../src/main/java/com/example/demo/transactions/dto/TransactionPageResponse.java) agrega la lista y los metadatos:

```json
{
  "transactions": [
    {
      "publicId": "txn-alice-09998",
      "timestamp": "2025-01-01T02:46:38Z",
      "amount": 99.99,
      "currency": "USD",
      "type": "DEBIT",
      "description": "Demo transaction 10000",
      "status": "REJECTED",
      "maskedAccount": "****1234"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 10000,
  "totalPages": 500
}
```

La respuesta real de la página predeterminada contiene hasta 20 elementos; el ejemplo muestra uno para explicar los campos.

## 8. Resultado de cada usuario

| Quién solicita | Identidad del principal | Resultado |
|---|---|---|
| Alice con `DEMO_TOKEN_ALICE` | `user-alice` | Su historial, paginado; 10 000 elementos en total. |
| Bob con `DEMO_TOKEN_BOB` | `user-bob` | Sus tres elementos, sin transacciones de Alice. |
| Usuario vacío con `DEMO_TOKEN_EMPTY` | `user-empty` | `200` con arreglo vacío y totales en cero. |
| Usuario restringido con `DEMO_TOKEN_NO_PERMISSION` | `user-restricted` | `403`; la solicitud no alcanza el controlador. |
| Sin token | Sin principal | `401`. |
| Token aleatorio/desconocido | No se autentica | `401`. |

## 9. Cómo se normalizan los errores

[`ApiExceptionHandler.java`](../src/main/java/com/example/demo/transactions/controller/ApiExceptionHandler.java) maneja errores del flujo MVC:

- `InvalidPaginationException`: 400 `VALIDATION_ERROR` para números enteros fuera de rango.
- `MethodArgumentTypeMismatchException`: 400 `VALIDATION_ERROR` si Spring no puede convertir un parámetro, por ejemplo `abc` o `1.5`.
- `MethodArgumentNotValidException`: 400 `VALIDATION_ERROR` genérico para validaciones MVC que lo produzcan.
- Cualquier otra excepción MVC: registra el detalle en el log del servidor y devuelve 500 `INTERNAL_ERROR` con un mensaje genérico.

El formato común está en [`ApiErrorResponse.java`](../src/main/java/com/example/demo/transactions/dto/ApiErrorResponse.java). Los errores de autenticación/autorización no pasan por `ApiExceptionHandler`: usan el `AuthenticationEntryPoint` y el `AccessDeniedHandler` de seguridad, configurados para devolver el mismo sobre JSON.

## 10. Cómo verificarlo

1. Sigue la guía [`quickstart.md`](../specs/001-view-transaction-history/quickstart.md) para crear cuatro tokens aleatorios únicos, ejecutar `.\mvnw.cmd clean test` e iniciar la aplicación.
2. Importa [`transaction-history.postman_collection.json`](../specs/001-view-transaction-history/postman/transaction-history.postman_collection.json).
3. Configura `baseUrl`, `transactionsPath`, `accessToken`, `otherUserId`, `emptyUserToken` y `noPermissionToken`. Los valores de token van sin el prefijo `Bearer`; la colección configura esa autenticación.
4. Ejecuta las solicitudes en orden. “Save User A history for comparison” debe ejecutarse antes de “Ignore supplied other user ID”, porque la segunda compara la respuesta con el historial guardado por la primera.

La suite automática usa JUnit 5, Mockito y MockMvc. Incluye autorización, aislamiento, validación, páginas vacías y 100 solicitudes de rendimiento contra las 10 000 semillas de Alice. El dato de p95 se mide en MockMvc dentro del proceso, por lo que no representa la latencia de una conexión de red real.

## 11. Qué generó el flujo de Spec Kit

Spec Kit se usó como flujo de trabajo de definición y ejecución de la funcionalidad. Los documentos explican y ordenan el trabajo; el código Java fue creado en la fase de implementación.

| Comando del flujo | Artefactos | Para qué sirven |
|---|---|---|
| `/speckit-constitution` | [`.specify/memory/constitution.md`](../.specify/memory/constitution.md) | Reglas generales: Java 17/Spring Boot 3, `ConcurrentHashMap`, capas, records, `BigDecimal` y pruebas. |
| `/speckit-specify` | [`spec.md`](../specs/001-view-transaction-history/spec.md), [`checklists/requirements.md`](../specs/001-view-transaction-history/checklists/requirements.md), [`.specify/feature.json`](../.specify/feature.json), [`postman/transaction-history.postman_collection.json`](../specs/001-view-transaction-history/postman/transaction-history.postman_collection.json) | Define el problema, historias de usuario, requisitos, criterios de aceptación y pruebas manuales. `feature.json` apunta a la especificación de esta funcionalidad. |
| `/speckit-clarify` | Actualización de [`spec.md`](../specs/001-view-transaction-history/spec.md) | Registra la decisión de autenticación Bearer y, después, la autorización explícita para incluir un proveedor Bearer local solo para demo porque el proyecto no tenía uno existente. |
| `/speckit-plan` | [`plan.md`](../specs/001-view-transaction-history/plan.md), [`research.md`](../specs/001-view-transaction-history/research.md), [`data-model.md`](../specs/001-view-transaction-history/data-model.md), [`contracts/transactions-api.yaml`](../specs/001-view-transaction-history/contracts/transactions-api.yaml), [`quickstart.md`](../specs/001-view-transaction-history/quickstart.md) | Decide la estructura técnica, compara decisiones, define los campos y reglas, describe el contrato HTTP y explica cómo ejecutar/verificar la demo. |
| `/speckit-tasks` | [`tasks.md`](../specs/001-view-transaction-history/tasks.md) | Convierte el plan en tareas ordenadas y verificables por historia de usuario. |
| `/speckit-implement` | `pom.xml`, Maven Wrapper, `.gitignore`, `src/main`, `src/test` y actualizaciones de documentación/tareas | Construye la aplicación, la configuración demo, las pruebas y verifica la implementación contra los requisitos. |

En una frase: **la especificación dice qué comportamiento se necesita; el plan describe cómo construirlo; el contrato define la API; las tareas organizan el trabajo; la implementación es el código que ejecuta ese diseño.**

