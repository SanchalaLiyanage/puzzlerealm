# External API interoperability

Fish Rescue retrieves a puzzle from the Marc Conrad Fish Game API through `FishGameApiClient`. The client validates JSON structure, a non-empty HTTPS question image URL, and non-negative fish/chest counts. It never follows the image URL.

Transient provider failures have bounded retry/backoff and a bounded circuit-breaker probe. Provider failures are classified as unavailable, timeout, invalid response, or circuit open; public errors do not expose provider content or puzzle answers.

```mermaid
sequenceDiagram
  participant R as Fish Rescue service
  participant DB as PostgreSQL
  participant F as Fish API
  R->>DB: reserve recovery lease (transaction)
  R->>F: GET puzzle (no database transaction)
  F-->>R: validated puzzle or categorized failure
  R->>DB: finalize challenge or mark provider failure (transaction)
```

Expected fish/chest counts and reservation tokens stay in persistence only. Automated provider tests should use a mock HTTP server; no acceptance evidence supports calling the live provider.
