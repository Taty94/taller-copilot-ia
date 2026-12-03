---
description: "Task list for transaction history query"
---

# Tasks: Transaction History Query

**Input**: Design documents from `specs/001-view-transaction-history/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/transactions-api.yaml`, `quickstart.md`

**Tests**: Unit tests are required by the project constitution. Add story-specific MVC/security tests for the specified HTTP behaviors.

**Organization**: Tasks are grouped by user story so each increment can be implemented and verified independently.

## Format: Checkbox, sequential task ID, optional parallel marker, story label when applicable, description with file path

- **[P]**: Can run in parallel with other marked tasks because files and prerequisites do not overlap.
- Story label: Required for user-story tasks, such as User Story 1.
- Every task names its implementation or test file path.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Create the Java 17 / Spring Boot 3 project scaffold.

- [X] T001 [P] Create the Maven Wrapper project and configure Java 17, Spring Boot 3, web, security, test, and security-test dependencies in `pom.xml`, `.mvn/wrapper/maven-wrapper.properties`, `mvnw`, and `mvnw.cmd`; do not add database or persistence dependencies.
- [X] T002 [P] Create the Spring Boot application entry point in `src/main/java/com/example/demo/DemoApplication.java`.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Establish shared HTTP errors and environment-configured, demo-only Bearer authentication before feature work.

- [X] T003 Create `ApiErrorResponse` and MVC exception mapping in `src/main/java/com/example/demo/transactions/dto/ApiErrorResponse.java` and `src/main/java/com/example/demo/transactions/controller/ApiExceptionHandler.java`; resolve `Error Response.error.code` and `Error Response.error.message` from `data-model.md` and avoid exposing internal exception details.
- [X] T004 Implement the environment-configured demo Bearer token properties, filter, and transaction security rules in `src/main/java/com/example/demo/transactions/config/DemoAuthProperties.java`, `src/main/java/com/example/demo/transactions/config/DemoBearerTokenAuthenticationFilter.java`, and `src/main/java/com/example/demo/transactions/config/TransactionSecurityConfiguration.java`; map tokens only to `Authenticated User.principal key` and `Authenticated User.authorities` from `data-model.md`, with no credentials defaulted in source.

**Checkpoint**: Project scaffold, common error format, and existing authentication integration are ready for all user stories.

---

## Phase 3: User Story 1 - Consultar historial paginado (Priority: P1) — MVP

**Goal**: An authenticated user can retrieve only their own transactions with valid pagination and deterministic ordering.

**Independent Test**: With a seeded authenticated user, request the default and a custom page; verify HTTP 200, only that user's records, stable ordering, and correct page metadata.

### Tests for User Story 1

Write these tests first and confirm they fail against the missing feature behavior before implementing the corresponding classes.

- [X] T005 [P] [US1] Add JUnit 5 / Mockito service tests for default and custom pages, timestamp ties, and page totals in `src/test/java/com/example/demo/transactions/service/TransactionHistoryServiceTest.java`.
- [X] T006 [P] [US1] Add repository tests for user-keyed lookup and immutable seeded snapshots in `src/test/java/com/example/demo/transactions/repository/InMemoryTransactionRepositoryTest.java`.
- [X] T007 [P] [US1] Add MVC tests for the successful default and custom-page response contract in `src/test/java/com/example/demo/transactions/controller/TransactionControllerTest.java`.

### Implementation for User Story 1

- [X] T008 [US1] Create the `Transaction` domain record and `TransactionResponse` DTO in `src/main/java/com/example/demo/transactions/domain/Transaction.java` and `src/main/java/com/example/demo/transactions/dto/TransactionResponse.java`; resolve `Transaction.publicId`, `Transaction.timestamp`, `Transaction.amount`, `Transaction.currency`, `Transaction.type`, `Transaction.description`, `Transaction.status`, and `Transaction.maskedAccount` from `data-model.md`.
- [X] T009 [US1] Create `TransactionPageResponse` in `src/main/java/com/example/demo/transactions/dto/TransactionPageResponse.java`; resolve `Transaction Page.transactions`, `Transaction Page.page`, `Transaction Page.size`, `Transaction Page.totalElements`, and `Transaction Page.totalPages` from `data-model.md`.
- [X] T010 [US1] Implement the user-keyed in-memory repository in `src/main/java/com/example/demo/transactions/repository/InMemoryTransactionRepository.java`; follow `In-Memory Read Model` and `Authenticated User.principal key` in `data-model.md`, publishing immutable lists ordered by timestamp descending and public ID ascending.
- [X] T011 [US1] Load startup transaction seeds for two distinct users, same-timestamp records, and an empty-history user in `src/main/java/com/example/demo/transactions/config/TransactionSeedConfiguration.java`; resolve every `Transaction` field from `data-model.md` and store only masked account references.
- [X] T012 [US1] Implement user-scoped pagination and metadata in `src/main/java/com/example/demo/transactions/service/TransactionHistoryService.java`; resolve `Transaction Page.transactions`, `Transaction Page.page`, `Transaction Page.size`, `Transaction Page.totalElements`, and `Transaction Page.totalPages` from `data-model.md`.
- [X] T013 [US1] Implement `GET /api/v1/transactions` and bind the authenticated principal in `src/main/java/com/example/demo/transactions/controller/TransactionController.java`; use `Authenticated User.principal key` from `data-model.md` as the sole owner selector and return the DTOs from `T008` and `T009`.

**Checkpoint**: The authenticated user's valid default and custom-page requests return only their history and the promised metadata. This is an MVP validation slice; do not release externally until User Story 2 passes.

---

## Phase 4: User Story 2 - Proteger la privacidad y el acceso (Priority: P1)

**Goal**: Other users' data cannot be reached by changing request parameters, and missing authentication or permission yields the required status and error envelope.

**Independent Test**: Compare histories for two principals, add the other user's `userId` to one request, and verify isolation; also verify 401 without authentication and 403 without the existing read permission.

### Tests for User Story 2

Write the security and isolation tests before changing route authorization.

- [X] T014 [P] [US2] Add tests proving two authenticated principals receive separate histories and a supplied `userId` does not change the result in `src/test/java/com/example/demo/transactions/controller/TransactionIsolationTest.java`; use `Authenticated User.principal key` from `data-model.md`.
- [X] T015 [P] [US2] Add tests for unauthenticated 401 and authenticated-without-read-permission 403 responses, including the common error envelope, in `src/test/java/com/example/demo/transactions/controller/TransactionAuthorizationTest.java`; resolve `Authenticated User.authorities` and `Error Response.error.code` / `Error Response.error.message` from `data-model.md`.

### Implementation for User Story 2

- [X] T016 [US2] Require `TRANSACTIONS_READ` for `GET /api/v1/transactions` in `src/main/java/com/example/demo/transactions/config/TransactionSecurityConfiguration.java`; ensure ownership still comes from `Authenticated User.principal key` in `data-model.md`, never from a request-supplied user ID.

**Checkpoint**: Cross-user access is prevented, client-supplied identity does not alter results, and authorization failures use the specified 401/403 behavior.

---

## Phase 5: User Story 3 - Manejar límites y entradas inválidas (Priority: P2)

**Goal**: Invalid paging input produces a clear 400; valid empty and out-of-range pages return correct empty results and totals.

**Independent Test**: Exercise non-numeric, negative, decimal, zero, and over-maximum paging values; then query beyond the end and as a user with no transactions.

### Tests for User Story 3

Write these tests first and confirm they fail for the missing boundary behavior.

- [X] T017 [P] [US3] Add MVC tests for missing/default, non-numeric, negative, decimal, and boundary `page`/`size` inputs in `src/test/java/com/example/demo/transactions/controller/TransactionPaginationValidationTest.java`; verify errors use `Error Response.error.code` and `Error Response.error.message` from `data-model.md`.
- [X] T018 [P] [US3] Add service and MVC tests for a page beyond the end and a user with no transactions in `src/test/java/com/example/demo/transactions/service/TransactionEmptyPageTest.java`; assert `Transaction Page.transactions`, `Transaction Page.totalElements`, and `Transaction Page.totalPages` from `data-model.md`.

### Implementation for User Story 3

- [X] T019 [P] [US3] Map integer conversion failures and paging-range violations to the common HTTP 400 response in `src/main/java/com/example/demo/transactions/controller/TransactionController.java` and `src/main/java/com/example/demo/transactions/controller/ApiExceptionHandler.java`; resolve `Transaction Page.page`, `Transaction Page.size`, `Error Response.error.code`, and `Error Response.error.message` from `data-model.md`.
- [X] T020 [P] [US3] Return empty transaction arrays with the requested page and actual totals for empty and out-of-range results in `src/main/java/com/example/demo/transactions/service/TransactionHistoryService.java`; resolve `Transaction Page.transactions`, `Transaction Page.page`, `Transaction Page.size`, `Transaction Page.totalElements`, and `Transaction Page.totalPages` from `data-model.md`.

**Checkpoint**: Every specified invalid input is rejected consistently, while valid empty results remain successful and retain correct totals.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Verify the full contract, demo performance, and documented run path.

- [X] T021 [P] Review and align the Postman scenarios, variables, and assertions with the implemented endpoint in `specs/001-view-transaction-history/postman/transaction-history.postman_collection.json`.
- [X] T022 [P] Validate SC-007 with 10 000 seeded transactions and at least 100 page requests in `src/test/java/com/example/demo/transactions/controller/TransactionPaginationPerformanceTest.java`; record the measured result and environment in `specs/001-view-transaction-history/quickstart.md`.
- [X] T023 Run the complete `.\mvnw.cmd clean test` and quickstart scenarios, confirm no database is required, and record any run prerequisites in `specs/001-view-transaction-history/quickstart.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 and T002 have no dependencies and can start immediately.
- **Foundational (Phase 2)**: Depends on Setup; T003 precedes T004. This phase blocks all user stories.
- **User Story 1 (Phase 3)**: Depends on Foundational; provides the query endpoint and owner-scoped page used by later stories.
- **User Story 2 (Phase 4)**: Depends on User Story 1 because its isolation and authorization tests exercise the implemented endpoint.
- **User Story 3 (Phase 5)**: Depends on User Story 1 because its boundary tests exercise the pagination endpoint; it can proceed in parallel with User Story 2 after User Story 1.
- **Polish (Phase 6)**: Depends on all three user stories.

### User Story Dependencies

- **User Story 1 (P1)**: Depends only on Phase 2; no dependency on another user story.
- **User Story 2 (P1)**: Depends on User Story 1 for the endpoint and user-scoped repository behavior.
- **User Story 3 (P2)**: Depends on User Story 1 for the endpoint and pagination service; independent of User Story 2.

### Within Each User Story

- Write and run the listed tests before implementing their behavior.
- In User Story 1, create domain/DTO records before repository/service code, then implement the controller after its service.
- In User Story 2, add authorization tests before tightening the endpoint permission rule.
- In User Story 3, add boundary tests before mapping invalid inputs and empty-page semantics.
- Keep each story's checkpoint green before moving to final validation.

### Parallel Opportunities

- Setup: T001 and T002 touch separate build and application-entry files.
- User Story 1: T005, T006, and T007 are separate test files and can be authored in parallel.
- User Story 2: T014 and T015 are separate test files and can be authored in parallel.
- User Story 3: T017 and T018 are separate test files; after they are written, T019 and T020 can be implemented in separate controller/handler and service files.
- After User Story 1, User Stories 2 and 3 can proceed in parallel because authorization configuration and pagination boundary logic are in separate files.
- In Polish, T021 can be prepared independently from T022's performance run; T023 waits until both are complete.

## Parallel Example: User Story 1

```text
Run together after Phase 2:
T005 — service behavior tests in src/test/java/com/example/demo/transactions/service/TransactionHistoryServiceTest.java
T006 — repository tests in src/test/java/com/example/demo/transactions/repository/InMemoryTransactionRepositoryTest.java
T007 — MVC contract tests in src/test/java/com/example/demo/transactions/controller/TransactionControllerTest.java
```

## Parallel Example: User Story 2

```text
Run together after User Story 1:
T014 — principal isolation tests in src/test/java/com/example/demo/transactions/controller/TransactionIsolationTest.java
T015 — authentication and permission tests in src/test/java/com/example/demo/transactions/controller/TransactionAuthorizationTest.java
```

## Parallel Example: User Story 3

```text
Run together after User Story 1:
T017 — invalid paging tests in src/test/java/com/example/demo/transactions/controller/TransactionPaginationValidationTest.java
T018 — empty and out-of-range tests in src/test/java/com/example/demo/transactions/service/TransactionEmptyPageTest.java
```

## Implementation Strategy

### MVP First (User Story 1)

1. Complete Setup and Foundational phases.
2. Complete User Story 1 and verify the authenticated user's valid paginated history.
3. Use this as an MVP validation slice only; do not expose it externally until User Story 2's isolation and authorization checks pass.

### Incremental Delivery

1. Add User Story 1 for the owner-scoped, ordered, paginated history.
2. Add User Story 2 and validate cross-user isolation plus 401/403 handling before release.
3. Add User Story 3 for strict paging validation and empty/out-of-range behavior.
4. Run the Postman collection, performance check, and full test suite.

### Parallel Team Strategy

1. Complete Setup and Foundational work together.
2. Complete User Story 1 as the shared endpoint foundation.
3. After User Story 1, assign User Story 2 authorization work and User Story 3 validation work to separate contributors.
4. Integrate and complete the Polish phase after both stories pass their independent tests.
