# Quickstart: Transaction History Query

## Prerequisites

- JDK 17 or newer. The project compiles with Java release 17; the current implementation environment has JDK 21.
- The Spring Boot application and Maven Wrapper in the project root.
- Four unique, disposable demo Bearer tokens configured in the environment. This local authentication provider is for demo/tests only and is not suitable for production.

## Start the application

From the application root, generate local demo tokens in the same PowerShell session that will run the app:

```powershell
$env:DEMO_TOKEN_ALICE = [guid]::NewGuid().ToString("N")
$env:DEMO_TOKEN_BOB = [guid]::NewGuid().ToString("N")
$env:DEMO_TOKEN_EMPTY = [guid]::NewGuid().ToString("N")
$env:DEMO_TOKEN_NO_PERMISSION = [guid]::NewGuid().ToString("N")
$env:DEMO_TOKEN_ALICE
$env:DEMO_TOKEN_BOB
$env:DEMO_TOKEN_EMPTY
$env:DEMO_TOKEN_NO_PERMISSION
```

Copy the printed values into the corresponding Postman variables. Do not use real credentials or commit token values.
All four values must be non-empty and unique; startup fails fast if the demo token configuration is invalid.

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Expected result: unit tests pass and the service starts with its in-memory seed data. No database or external persistence service is started. The no-permission token is mapped without `TRANSACTIONS_READ`.
If port 8080 is already in use, set `$env:SERVER_PORT = "8081"` before starting the application and update Postman's `baseUrl` to `http://localhost:8081`.

## Configure and run the Postman collection

Import [transaction-history.postman_collection.json](./postman/transaction-history.postman_collection.json) into Postman and set these collection variables:

| Variable | Value |
|---|---|
| `baseUrl` | `http://localhost:8080` or the local service URL |
| `transactionsPath` | `/api/v1/transactions`, unless the application contract is changed |
| `accessToken` | Value of `DEMO_TOKEN_ALICE` |
| `otherUserId` | `user-bob`, used by the ignored-user-ID test |
| `emptyUserToken` | Value of `DEMO_TOKEN_EMPTY` |
| `noPermissionToken` | Value of `DEMO_TOKEN_NO_PERMISSION` |

Run the collection in order. The isolation section saves the first user's baseline response and compares it with a request containing the other user's `userId`; running just that second request cannot perform the comparison.

Expected outcomes:

- Default query returns HTTP 200, page 0, size 20, and only the authenticated user's public, masked transaction fields.
- Explicit pagination and maximum `size=100` return correct metadata; transactions are newest-first with the public-ID tie-break.
- A page beyond the end and an empty user's history return HTTP 200 with an empty transaction array and correct totals.
- Supplying another user's ID does not change the authenticated user's result.
- Missing authentication returns HTTP 401; authenticated access without permission returns HTTP 403.
- Each invalid `page` or `size` request returns HTTP 400 with the shared `error.code` / `error.message` envelope and no internal details.

## Performance check

Load 10 000 seeded transactions for a user and run at least 100 valid page requests in the local demo environment. Verify that at least 95% complete in under 2 seconds, as required by SC-007.

**Measured local result**: 100 full-page MockMvc requests (`size=100`) against 10 000 seeded transactions had a p95 of **5 ms** in this Windows 11 environment (JDK 21.0.12.1, Maven Wrapper 3.9.9). This is an in-process demo measurement, not a production or network-latency guarantee. The code targets Java 17 bytecode.

## Contract and model references

- API contract: [contracts/transactions-api.yaml](./contracts/transactions-api.yaml)
- Domain and pagination rules: [data-model.md](./data-model.md)
