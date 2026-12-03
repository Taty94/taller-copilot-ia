# Research: Transaction History Query

## Decisions

### 1. Bind and validate pagination at the HTTP boundary

- **Decision**: Bind `page` and `size` as integer request parameters with defaults 0 and 20. Reject conversion failures, negative `page`, and `size` outside 1–100 before querying the repository. Normalize conversion and range failures to the shared error envelope.
- **Rationale**: Spring MVC supports query-parameter binding, default values, and type conversion. Non-numeric and decimal values therefore fail before the service is called; range rules remain explicit and testable.
- **Alternatives considered**: Accept raw strings and write a separate parser (unnecessary duplication); allow framework-default error bodies (violates the single-envelope requirement).

### 2. Scope every lookup from the authenticated principal

- **Decision**: Obtain the authenticated user key from the existing security principal and pass it inward to the service/repository. Do not accept a user key as a history selector. Treat a supplied `userId` query parameter as ignored compatibility input.
- **Rationale**: The repository query itself is scoped to the trusted principal, so a client-controlled identifier cannot widen access. Existing authentication remains outside this feature.
- **Alternatives considered**: Accepting `userId` as a filter (creates an insecure direct-object-reference risk); adding a new authentication provider (outside scope).

### 3. Normalize MVC and security errors through their respective boundaries

- **Decision**: Use a controller-level advice to map pagination/conversion and application errors to `{"error":{"code":"...","message":"..."}}`. Configure the existing security entry point and access-denied handler to produce that same envelope for 401 and 403; never send exception messages or stack traces to clients.
- **Rationale**: MVC advice handles controller exceptions, while authentication and authorization failures can occur in the security filter chain before controller dispatch. Both paths need explicit normalization.
- **Alternatives considered**: Relying only on controller advice (does not cover filter-chain errors); returning Spring's default problem body (does not match the specified envelope).

### 4. Keep seeded data immutable after startup

- **Decision**: Store each authenticated user's already sorted transaction list as an immutable value in a `ConcurrentHashMap`. Load seed data at startup. Sort by timestamp descending and public ID ascending before publishing each list; paginate that stable snapshot.
- **Rationale**: The map supports concurrent lookups and map operations. Immutable list values avoid unsafe in-place mutations and make totals, ordering, and page slices consistent for this read-only feature. Pre-sorting avoids repeating a full sort for each request.
- **Alternatives considered**: A plain `HashMap` (does not satisfy the constitution's concurrency requirement); mutable `ArrayList` values (unsafe if changed while requests read); sorting on every request (unneeded repeated work for seeded read-only data); a database (explicitly prohibited).

### 5. Use an explicit public wire contract

- **Decision**: Use `GET /api/v1/transactions` as the initial route, matching the configurable Postman collection. Represent timestamps as ISO-8601 instants, currencies as uppercase ISO 4217 alphabetic codes, and amounts as JSON decimal numbers backed by `BigDecimal`. Use uppercase wire values `DEBIT`/`CREDIT` and `PENDING`/`COMPLETED`/`REJECTED`.
- **Rationale**: This gives the collection and implementation a deterministic contract without exposing internal identifiers. An instant gives comparable ordering independent of the original UTC offset; the decimal representation preserves the exact decimal text emitted by the service.
- **Alternatives considered**: Lexically sorting timestamp strings (incorrect when offsets differ); exposing implementation entity fields directly (risks leaking owner/internal identifiers); locale-specific currency names (ambiguous across clients).

### 6. Keep verification aligned with the constitution

- **Decision**: Use Maven Wrapper for the proposed demo build; use JUnit 5 and Mockito for service/repository unit tests, Spring MVC test support for request binding, status, and response contract, and the Postman collection for end-to-end checks.
- **Rationale**: There is no build file in the current repository. Maven is a conventional, self-contained default for a small Spring Boot demo; the wrapper pins the build-tool version for repeatable use. Spring Boot's test starter supplies JUnit Jupiter and Mockito support.
- **Alternatives considered**: Gradle (valid, but no project convention exists to preserve); manual tests only (do not meet the constitution's unit-test requirement).

## Source Notes

- Spring Framework, [`@RequestParam`](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestparam.html): request parameter binding, defaults, and type conversion.
- Spring Framework, [MVC Validation](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-validation.html): validation exception types vary with the controller signature and Spring Framework version; normalize the exceptions supported by the selected Spring Boot 3 baseline.
- Spring Framework, [REST Error Responses](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html): controller advice and `ResponseEntityExceptionHandler` can centralize MVC response bodies; error details can be customized to avoid implementation disclosure.
- Spring Security, [Servlet Authentication Architecture](https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html): authenticated principal is available through the security context and MVC's `@AuthenticationPrincipal` integration.
- Spring Security, [Spring MVC Integration](https://docs.spring.io/spring-security/reference/servlet/integrations/mvc.html): principal argument resolution and request-level authorization integration.
- Oracle Java 17 API, [`ConcurrentHashMap`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html): concurrent map operations and weakly consistent iteration; immutable values avoid relying on map thread-safety to protect mutable lists.
- Spring Boot 3.4, [Testing](https://docs.spring.io/spring-boot/3.4/reference/testing/index.html): `spring-boot-starter-test` provides JUnit Jupiter and common test support.
- JUnit 5.11, [User Guide](https://junit.org/junit5/docs/5.11.4/user-guide/): JUnit Jupiter programming and test-running model.
- Mockito, [API documentation](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html): mocking and stubbing APIs used to isolate service collaborators.

## Remaining Implementation Decisions

- The project has no application source, build file, or security configuration. During implementation, preserve any authentication setup supplied by the eventual application scaffold; do not infer token validation or invent credentials from this design.
- The default route and Maven choice are design defaults. Keep the route aligned with the Postman collection, and adjust both together if the application scaffold establishes a different API convention.
