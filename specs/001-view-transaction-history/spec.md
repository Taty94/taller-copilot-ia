# Feature Specification: Transaction History Query

**Feature Branch**: `001-view-transaction-history` (no branch hook configured)

**Created**: 2026-12-02

**Status**: Draft

**Input**: User description: Consulta paginada y segura del historial de transacciones del usuario autenticado, con orden cronológico, control de acceso, validaciones y colección de pruebas Postman.

## Clarifications

### Session 2026-12-02

- Q: ¿Qué mecanismo usa la autenticación existente para autorizar las peticiones de la colección Postman? → A: Bearer token.
- Q: El directorio del proyecto no contiene autenticación. ¿Qué debe hacer el demo autónomo? → B: Incluir autenticación Bearer solo para demo, configurable por variables de entorno; no se considera apta para producción.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Consultar historial paginado (Priority: P1)

Como usuario autenticado, quiero consultar mi historial de transacciones por páginas para revisar mis movimientos recientes sin recibir todo el historial de una vez.

**Why this priority**: Es el valor central de la funcionalidad.

**Independent Test**: Consultar páginas de un usuario con transacciones y verificar sus elementos, orden y metadatos de paginación.

**Acceptance Scenarios**:

1. **Given** un usuario autenticado con transacciones, **When** consulta sin parámetros de paginación, **Then** recibe la página 0 con tamaño 20, únicamente sus transacciones, ordenadas de más reciente a más antigua.
2. **Given** un usuario con más transacciones que el tamaño solicitado, **When** consulta una página válida con `page` y `size`, **Then** recibe como máximo `size` elementos y metadatos que reflejan la página solicitada, su tamaño, el total de elementos y el total de páginas.
3. **Given** dos transacciones con la misma fecha y hora, **When** se consulta el historial, **Then** aparecen en orden estable por identificador público ascendente.

### User Story 2 - Proteger la privacidad y el acceso (Priority: P1)

Como usuario autenticado, quiero que solo se consulten mis transacciones para mantener privado mi historial y los datos de otros usuarios.

**Why this priority**: Evitar la exposición cruzada de historiales y datos sensibles es un requisito esencial.

**Independent Test**: Consultar con credenciales de dos usuarios distintos, incluyendo una petición manipulada con el identificador del otro usuario, y comprobar que cada respuesta contiene exclusivamente los datos propios.

**Acceptance Scenarios**:

1. **Given** dos usuarios con transacciones distintas, **When** el primero consulta su historial, **Then** la respuesta no contiene transacciones del segundo usuario.
2. **Given** un usuario autenticado, **When** envía un identificador de otro usuario en la petición, **Then** ese valor se ignora y la respuesta sigue limitada al usuario autenticado.
3. **Given** una petición sin sesión autenticada, **When** se consulta el historial, **Then** el sistema responde `401` en el formato de error común.
4. **Given** una sesión autenticada sin permiso para consultar transacciones, **When** se consulta el historial, **Then** el sistema responde `403` en el formato de error común.

### User Story 3 - Manejar límites y entradas inválidas (Priority: P2)

Como usuario, quiero recibir errores claros para valores de paginación inválidos y resultados vacíos válidos para no confundir errores con historiales sin movimientos.

**Why this priority**: La validación y los resultados vacíos hacen que la consulta sea predecible en los límites.

**Independent Test**: Probar parámetros inválidos, una página más allá del final y usuarios con historial vacío; verificar códigos de respuesta, formato y totales.

**Acceptance Scenarios**:

1. **Given** parámetros de paginación válidos, **When** `page` es omitido o no negativo y `size` está entre 1 y 100, **Then** se acepta la petición, aplicando los valores predeterminados donde corresponda.
2. **Given** un parámetro de paginación no numérico, negativo, decimal, o un `size` de 0 o 101, **When** se consulta el historial, **Then** se responde con error de validación claro y formato común.
3. **Given** una página posterior a la última, **When** se consulta esa página, **Then** se devuelve una lista vacía con los totales reales del historial.
4. **Given** un usuario sin transacciones, **When** consulta su historial, **Then** recibe una lista vacía, cero elementos y cero páginas, sin error.

### Edge Cases

- `page` y `size` ausentes usan respectivamente 0 y 20.
- `page` no numérico, negativo o decimal se rechaza; `page=0` es válido.
- `size` no numérico, negativo o decimal se rechaza; `size=0` y `size=101` se rechazan; los límites 1 y 100 son válidos.
- Las páginas fuera del rango devuelven una lista vacía y conservan el total correcto.
- Fechas y horas idénticas se ordenan de manera determinista por identificador público ascendente.
- Un historial sin transacciones es un resultado válido: lista vacía, total de elementos 0 y total de páginas 0.
- Los errores de validación, autenticación, permisos y errores inesperados comparten el mismo sobre de respuesta y no revelan detalles internos.
- Ninguna respuesta incluye identificadores internos, identificadores de propietario ni números de cuenta sin enmascarar.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST permitir que un usuario autenticado consulte su historial de transacciones sin modificarlo.
- **FR-002**: El sistema MUST determinar el propietario del historial exclusivamente desde la identidad autenticada. MUST ignorar cualquier identificador de usuario suministrado en la petición y MUST impedir el acceso a transacciones de otros usuarios.
- **FR-003**: El sistema MUST aceptar `page` como entero mayor o igual a 0, con valor predeterminado 0, y `size` como entero entre 1 y 100 inclusive, con valor predeterminado 20.
- **FR-004**: El sistema MUST rechazar valores no numéricos, negativos o decimales para `page` o `size`, y valores `size` fuera del rango permitido, con un error de validación claro.
- **FR-005**: El sistema MUST ordenar las transacciones por fecha y hora descendentes; para fechas y horas idénticas MUST usar el identificador público ascendente como desempate estable.
- **FR-006**: Cada respuesta exitosa MUST contener `transactions`, `page`, `size`, `totalElements` y `totalPages`. `page` MUST indicar la página solicitada; los totales MUST reflejar todas las transacciones del usuario autenticado, no solo los elementos de la página.
- **FR-007**: `totalPages` MUST ser cero cuando no haya elementos y, en los demás casos, el menor entero mayor o igual a `totalElements / size`.
- **FR-008**: Cada elemento de `transactions` MUST incluir solamente los campos públicos de transacción definidos en Key Entities. MUST NOT exponer identificadores internos, identificadores de usuario ni datos de cuenta sin enmascarar.
- **FR-009**: Una página válida fuera del rango MUST responder con `transactions` vacío y totales correctos. Un usuario sin transacciones MUST recibir una respuesta exitosa con `transactions` vacío y totales en cero.
- **FR-010**: Una petición sin sesión MUST responder con HTTP `401`; una sesión autenticada sin permiso para consultar MUST responder con HTTP `403`.
- **FR-011**: Todos los errores MUST usar el mismo formato: `{"error":{"code":"...","message":"..."}}`. Los mensajes de validación MUST identificar el parámetro inválido de forma comprensible; ninguna respuesta de error MUST revelar excepciones, trazas ni detalles internos.
- **FR-012**: El entregable MUST incluir una colección Postman importable para verificar los casos exitosos, de aislamiento, acceso, validación y resultados vacíos. La colección MUST permitir configurar la dirección del servicio y las credenciales de prueba.
- **FR-013**: Los datos semilla MUST estar disponibles al iniciar el entorno de prueba e incluir casos que permitan verificar aislamiento entre usuarios, fechas idénticas, usuario sin transacciones y usuario sin permiso.

### Key Entities *(include if feature involves data)*

- **Transacción**: Movimiento asociado a un único usuario. Incluye identificador público, fecha y hora, monto, moneda, tipo (`débito` o `crédito`), descripción, estado (`pendiente`, `completada` o `rechazada`) y referencia de cuenta enmascarada. La respuesta muestra el identificador público, nunca el identificador interno ni el propietario.
- **Página de transacciones**: Resultado de una consulta que contiene la lista `transactions`, número de página `page`, tamaño `size`, total `totalElements` y total de páginas `totalPages`.
- **Usuario autenticado**: Identidad y permisos establecidos por el mecanismo de autenticación existente; determina qué historial puede consultarse.
- **Error**: Respuesta con un código y un mensaje en el sobre común `error`, sin información interna.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: En todos los casos de prueba con dos usuarios, el 100% de las transacciones devueltas pertenecen al usuario autenticado, incluso si la petición incluye un identificador ajeno.
- **SC-002**: El 100% de las consultas válidas devuelve los valores esperados de página, tamaño y totales; cada página contiene como máximo el tamaño solicitado.
- **SC-003**: El 100% de las transacciones de cada página respeta el orden descendente por fecha y el desempate ascendente por identificador público.
- **SC-004**: El 100% de los valores inválidos de `page` y `size` devuelve error de validación; las peticiones sin sesión y sin permiso devuelven respectivamente `401` y `403`.
- **SC-005**: El 100% de los elementos de respuesta expone únicamente los campos permitidos y referencias de cuenta enmascaradas; el 100% de los errores usa el formato común sin detalles internos.
- **SC-006**: En los casos de página fuera de rango y usuario sin transacciones, el usuario recibe una lista vacía y los totales correctos sin error inesperado.
- **SC-007**: Con hasta 10 000 transacciones para un usuario, al menos el 95% de las consultas de página completa resultados en menos de 2 segundos.
- **SC-008**: Una persona que use la colección de prueba puede verificar los escenarios principales de éxito, aislamiento, autorización, validación y vacío sin editar sus solicitudes.

## Assumptions

- El demo autónomo incluye un proveedor Bearer local cuyos tokens y permisos se configuran mediante variables de entorno. Este proveedor existe para ejecutar las pruebas y la colección Postman; no es una solución de autenticación de producción y debe sustituirse al integrar un proveedor real.
- La funcionalidad es de solo lectura y no incorpora filtros, exportación ni operaciones para crear, editar o eliminar transacciones.
- Los datos semilla se cargan al arrancar el entorno de prueba. Incluirán al menos dos usuarios con historiales diferenciados, un usuario sin transacciones, un caso sin permiso y dos transacciones con fecha y hora idénticas.
- Si dos transacciones tienen la misma fecha y hora, el identificador público se compara ascendentemente para fijar un orden reproducible.
- La cuenta enmascarada oculta todos sus caracteres salvo, como máximo, sus últimos cuatro dígitos.
- La colección Postman usa Bearer token y contiene valores editables para la dirección del servicio, la ruta de consulta y las credenciales; deben configurarse según el entorno.
- El objetivo de rendimiento de SC-007 es un umbral inicial para el demo y se mide con el entorno de prueba y datos semilla indicados.
