# External API interoperability

**Protocol:** HTTPS, REST, JSON. The Fish Game API (Marc Conrad, `https://marcconrad.com/uob/fish/`) returns a puzzle image URL plus the expected fish and chest counts. Interoperability here means a system written by someone else, on another server, that this application consumes through an agreed contract.

`FishGameApiClient` (package `fishgame`) is an **anti-corruption layer**: the rest of the application sees only `FishGamePuzzle`, never provider JSON.

```mermaid
sequenceDiagram
  participant R as Fish Rescue service
  participant DB as PostgreSQL
  participant F as Fish Game API
  R->>DB: reserve recovery lease (short transaction)
  R->>F: GET puzzle (no database transaction)
  F-->>R: JSON {question, fish, chest}
  R->>R: validate (HTTPS URL, non-negative counts)
  R->>DB: finalise challenge (short transaction)
```

## Resilience

| Concern | Handling |
| --- | --- |
| Slow provider | Connect timeout 3 s, read timeout 5 s |
| Transient failure | Retry on timeout and 5xx only, exponential backoff, bounded attempts |
| Provider down | Circuit breaker: opens after 5 failures, half-open probe after 30 s |
| Bad data | Response validated; HTTPS-only image URL; invalid data is never retried |
| Information leakage | Errors are classified (`TIMEOUT`, `UNAVAILABLE`, `INVALID_RESPONSE`, `CIRCUIT_OPEN`) and mapped to safe problem responses; expected answers and reservation tokens stay in the database |
| Observability | Micrometer metrics: requests, retries, errors by category, latency, circuit state (`fish_game_provider_circuit_open`) |

## Our own contract

The React client consumes this backend as REST/JSON documented with OpenAPI (Swagger UI, disabled in production). Errors use RFC 9457 problem details with a machine-readable `code`.

## Alternatives

* **gRPC / SOAP**: not offered by the provider, which already speaks HTTP/JSON.
* **Resilience4j** could replace the hand-written breaker. It was kept small and dependency-free so each state transition is easy to explain and test.
* A message queue would suit asynchronous provider work; here the player waits for the puzzle, so a synchronous call with a timeout is appropriate.
