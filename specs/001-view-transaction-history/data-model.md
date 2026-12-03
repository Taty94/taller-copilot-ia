# Data Model: Transaction History Query

## Transaction

One immutable transaction belonging to exactly one user. Ownership is represented by the user-keyed repository collection and is never serialized to the response.

| Field | Domain representation | Public response | Rules |
|---|---|---|---|
| Public ID | String | `publicId` | Unique per transaction; stable ascending tie-break key |
| Timestamp | `Instant` | `timestamp` | ISO-8601 instant; sorted descending |
| Amount | `BigDecimal` | `amount` | JSON decimal number; never use binary floating-point in domain calculations |
| Currency | Uppercase ISO 4217 alphabetic code | `currency` | Three-letter code |
| Type | `DEBIT` or `CREDIT` | `type` | No state transition |
| Description | String | `description` | Returned as provided by the seeded transaction |
| Status | `PENDING`, `COMPLETED`, or `REJECTED` | `status` | Read-only view; transitions are out of scope |
| Masked account reference | Masked string | `maskedAccount` | Expose no more than the last four digits; do not return a raw account value |

### Relationships and invariants

- Each transaction belongs to one authenticated user.
- The public ID uniquely identifies a transaction for stable ordering; it is not the internal transaction key.
- Results are scoped to one principal before page selection.
- Order is `timestamp DESC, publicId ASC`.
- The feature does not create, update, or delete transactions.
- Seed at least two users with distinct histories, an empty-history user, a user without the read permission, and two records with the same timestamp.

## Authenticated User

The demo-only Bearer authentication maps configured environment tokens to a principal key and authorities. The history query uses only the principal key to select the user's collection; a request-provided `userId` is ignored. Neither the principal key nor authorities are returned in transaction DTOs. This local provider is for the demo and tests only, not production authentication.

## Transaction Page

The response contains the transaction slice and metadata:

| Field | Type | Rule |
|---|---|---|
| `transactions` | Array of transaction response records | Contains only the requested page |
| `page` | Integer | Requested zero-based page; defaults to 0 |
| `size` | Integer | Requested page size; defaults to 20; range 1–100 |
| `totalElements` | Integer | Count of all transactions for the authenticated user |
| `totalPages` | Integer | `0` for an empty history; otherwise `ceil(totalElements / size)` |

For a valid page beyond the last page, return an empty array while keeping the requested page, page size, and actual totals. For an empty history, return an empty array, `totalElements = 0`, and `totalPages = 0`.

## Error Response

Every error uses the same structure:

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "page must be a non-negative integer"
  }
}
```

The message identifies invalid paging input clearly. Authentication, authorization, and unexpected errors use the same structure and do not expose stack traces, exception messages, or internal identifiers.

## In-Memory Read Model

- Top-level structure: `ConcurrentHashMap<AuthenticatedUserId, List<Transaction>>`.
- Seed each value as an immutable list pre-sorted by timestamp descending and public ID ascending.
- Compute total count from the authenticated user's list before slicing.
- Compute page offset using a wide integer type; return an empty slice when the offset is at or beyond the list size.
- No writes occur after seed initialization in this feature. A future writer would need to replace a user's list atomically rather than mutate a published list.
