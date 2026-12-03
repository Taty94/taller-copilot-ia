<!--
Sync Impact Report
Version change: unresolved scaffold -> 1.0.0
Modified principles:
- Principle 1 placeholder -> I. Persistencia exclusivamente en memoria
- Principle 2 placeholder -> II. Arquitectura simple en capas y DTO records
- Principle 3 placeholder -> III. Precisión para montos
- Principle 4 placeholder -> IV. Pruebas unitarias
- Fifth scaffold principle slot removed to honor the four requested principles
Added sections: Restricciones técnicas; Flujo de desarrollo y calidad
Removed sections: none
Follow-up TODO: confirm the original adoption date for RATIFICATION_DATE.
-->
# Demo Java Spring Boot Constitution

## Core Principles

### I. Persistencia exclusivamente en memoria
La aplicación MUST mantener todo su estado únicamente en memoria mediante
`ConcurrentHashMap`. MUST NOT usar bases de datos ni mecanismos de persistencia
externa. Esta restricción mantiene el alcance y la operación del proyecto demo simples.

### II. Arquitectura simple en capas y DTO records
La aplicación MUST organizar su lógica en las capas Controller, Service y Repository,
con responsabilidades separadas. MUST usar Java records para los DTO. No se añadirán
capas o patrones adicionales sin una necesidad demostrable.

### III. Precisión para montos
Todo monto y operación monetaria MUST usar `BigDecimal`. MUST NOT representar montos
con `float` o `double`, para evitar errores de precisión.

### IV. Pruebas unitarias
La lógica de negocio MUST contar con pruebas unitarias básicas usando JUnit 5 y Mockito.
Las pruebas MUST verificar los comportamientos relevantes de forma aislada y MUST
ejecutarse satisfactoriamente antes de integrar cambios.

## Restricciones técnicas

El proyecto MUST usar Java 17 y Spring Boot 3. Las dependencias y soluciones elegidas
MUST respetar los principios de persistencia en memoria y arquitectura definidos aquí.

## Flujo de desarrollo y calidad

Los cambios MUST incluir o actualizar pruebas unitarias cuando alteren comportamiento.
La revisión MUST comprobar el cumplimiento de esta constitución; cualquier excepción
requiere justificación y aprobación explícitas.

## Governance

Las enmiendas MUST actualizar esta constitución y documentar el motivo del cambio.
Los cambios incompatibles con principios vigentes requieren aprobación explícita antes
de su adopción.

El versionado MUST seguir SemVer: MAJOR para eliminar o redefinir de forma incompatible
un principio; MINOR para agregar principios o secciones o ampliar materialmente sus
requisitos; PATCH para aclaraciones editoriales que no alteren obligaciones.

Toda revisión de cambios MUST verificar el cumplimiento de los principios y las pruebas
unitarias aplicables. Las excepciones MUST quedar justificadas y aprobadas explícitamente.

**Version**: 1.0.0 | **Ratified**: TODO(RATIFICATION_DATE): confirmar fecha de adopción original | **Last Amended**: 2026-12-02
