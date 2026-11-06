# Testing evidence

Results recorded on 2026-11-06 (Windows, JDK 21, Maven 3.9, Node, offline Maven repository).

## Backend: `mvn -o test`

| Result | Count |
| --- | --- |
| Tests run | 184 |
| Failures | 0 |
| Errors | 5 (all `FishGameApiClientTest`: "Unable to establish loopback connection", the test's local mock HTTP server cannot bind a loopback socket in this environment) |
| Skipped | 4 (3 `FishGameApiLiveTest`, which call the real provider only when enabled; 1 `PuzzleRealmBackendApplicationTests`, skipped because Docker is not running) |

The 5 errors are an environment limitation of the test harness, not an assertion failure. They must be re-run on a machine that allows loopback sockets before submission. Do not claim them as passing.

### What the new tests prove

| Theme | Test | Proves |
| --- | --- | --- |
| Design | `ModuleBoundaryTest` | `game` never imports `fishrescue`; controllers never import repositories |
| Design | `GameSessionTimeoutTest`, `GameSessionServiceRecoveryResponseTest` | Services work through ports (`CurrentPlayer`, `RecoveryStatusSource`), ownership uses the player profile id |
| Identity | `AdminSecurityTest` | Anonymous 401, PLAYER 403, ADMIN 200 on `/api/v1/admin/**` |
| Identity | `UserLockoutTest`, `AuthServiceImplTest` | Lock after 5 failures, lock expiry, same answer for all registration conflicts and locked accounts, identity event carries no secrets |
| Identity | `GameSessionTimeoutSecurityTest` | 401 without session, 403 without CSRF |
| Events | `OutboxEventRecorderTest`, `LeaderboardProjectorTest`, `PlayerStatisticsProjectorTest`, `RewardsProjectorTest` | Events are recorded; redelivery does not double count |
| Interoperability | `FishGameApiClientTest` | Validation, retries, timeout mapping, circuit breaker (needs loopback sockets) |

### Integration tests that need Docker

`*IT` classes (`PostgresFlywayIT`, `LeaderboardFlowIT`, `OceanQuestFlowIT`, `WordScrambleHttpFlowIT`, `WordScrambleLifecycleIT`, `UserRepositoryPostgresIT`) and the application smoke test run against PostgreSQL via Testcontainers:

```powershell
mvn clean verify
```

The CI workflow (`.github/workflows/verify.yml`) provisions the services and runs the same command. These have **not** been executed in the environment above.

## Frontend: `npx vitest run`

12 test files, 123 tests, all passing. `tsc -b` reports no type errors.
