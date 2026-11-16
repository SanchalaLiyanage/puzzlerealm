# JPA, repository and service changes for V27 (as implemented)

Status: **applied** on branch `feat/frontend`, uncommitted. `V27__consolidate_schema.sql` is installed in
`src/main/resources/db/migration`; the copy in this folder is identical.

Verified: `mvn test` (195 tests) shows the same 5 errors as before the change (`FishGameApiClientTest`, "Unable to establish
loopback connection" in the sandbox) and nothing new. All 37 integration tests pass against a real PostgreSQL 17 that Flyway
built from V1 to V27, and the application context (Hibernate `ddl-auto: validate`) also boots against a database that was
migrated from populated V26 data.

Principle: each module keeps its entity names and most of its public methods; only the mapping changed. Shared storage uses
single-table inheritance, so the six per-game entities and their repositories survive as typed classes.

## Entities

| Old | Now | Notes |
|---|---|---|
| `User`, `PlayerProfile` | `auth.entity.Player` on `players` | Two ids: `getId()` (player id, referenced by every game table) and `getUserId()` (account id; session principal and `AuthResponse.userId`). `@DynamicUpdate` so entities sharing the row write only their own columns |
| `PlayerSettings` | same class, now mapped to `players` | Settings columns only; `@DynamicUpdate`; always loaded, never inserted. `updatedAt` maps `settings_updated_at` (null = never saved). `SettingsService` and its tests barely changed |
| `PlayerAvatar` | `PlayerAvatarRepository` (JDBC, plain `@Repository` class) | Avatar bytes are **not** mapped into any entity. `Player.markAvatarUploaded` is flushed first (the table CHECK needs the marker), then `store(...)` |
| `CodebreakPuzzle`, `WordScramblePuzzle` | plain value classes `codebreak.domain.CodebreakPuzzle`, `wordscramble.domain.WordScrambleRoundPuzzle` | Stored in `GameRound.puzzle` (JSONB). `CodebreakPuzzleRepository` / `WordScramblePuzzleRepository` are now `@Repository` classes over `GameRoundRepository`; they are the only code that knows the document shape. `GameRound.getPuzzle()` is never used by a DTO |
| `GameRound` | + `puzzle`; `earnedScore` is `insertable=false, updatable=false` | The database derives it (generated column); `recordScore` still sets the in-memory value |
| `CodebreakGuess`, `WordScrambleAttempt`, `FishRescueAttempt`, `OceanQuestAttempt` | subclasses of `common.persistence.Attempt` (`attempts.kind`) | Typed accessors read the JSONB `detail`. `CodebreakGuess` gains a `correct` argument; `FishRescueAttempt` takes its number from `challenge.getAttemptsUsed()` (call `recordAttempt()` first) |
| `FishRescueChallenge` + `FishRescueChallengeReservation` | one `FishRescueChallenge extends common.persistence.Challenge` | `reserve(...)`, `providerFailed`, `reclaim`, `activate(...)` (was "create challenge + complete reservation"). `FishRescueChallengeStatus` gains `RESERVED`, `PROVIDER_FAILED`; `isIssued()` separates reservation from challenge. `FishRescueReservationStatus` and the reservation repository are gone |
| `OceanQuestChallenge` | `extends Challenge` | Constructor gains `playerId` (needed by the composite FK to the run) |
| `OceanQuestRun` | `activeSlot` removed | "One active run per mission" is the partial unique index `uk_ocean_quest_one_active_run`; the existing `DataIntegrityViolationException` handling is unchanged |
| `RewardLedgerEntry`, `ScoreAward`, `RewardRedemption` | `rewards.entity.PointLedgerEntry` on `point_ledger` | `earned(...)` and `redeemed(...)` factories. The balance and rankings are `SUM(points)`. A redemption is one SPEND row (id = what the API returns as the redemption id) |
| `RewardAchievementUnlock`, `OceanQuestAchievementUnlock` | `common.persistence.PlayerAchievement` | Each module asks only for its own codes via `findByPlayerIdAndCodeIn` |
| `ProcessedDomainEvent` | `event.outbox.ConsumedEvents` (JDBC) | `isConsumed` / `markConsumed` write `domain_event_outbox.consumed_by` with an atomic `\|\|` update, so concurrent consumers cannot overwrite each other. Idempotency of the points still comes from `UNIQUE(event_id)` on the ledger |
| `PlayerGameStatistics` | `@Immutable`, maps the `player_game_statistics` view | Read-only; no setters. `updatedAt` is the latest finished round |

Deleted: `User`, `PlayerProfile`, `PlayerAvatar`, `UserRepository`, `PlayerProfileRepository`, the two puzzle entities,
`RewardRedemption(+Repository)`, `RewardAchievementUnlock(+Repository)`, `OceanQuestAchievementUnlock(+Repository)`, `ScoreAward(+Repository)`,
`ProcessedDomainEvent(+Repository)`, `FishRescueChallengeReservation(+Repository)`, `FishRescueReservationStatus`,
`LeaderboardProjector` and `PlayerStatisticsProjector` (the ledger row written by `RewardsProjector` already is the leaderboard
entry, and statistics are derived).

## Behaviour that changed on purpose

* **One points projector.** `RewardsProjector` writes the single ledger row. Fish Rescue sessions can still earn ledger points
  (they did before); the leaderboard query keeps them off the board by filtering `source` to `LeaderboardGame` names.
* **Leaderboard SQL** reads `point_ledger` (`entry_type = 'EARN'`, `occurred_at`) and joins `players` once instead of
  `player_profiles` and `users`; the opt-out anti-join targets `players.show_on_leaderboard`.
* **Fish Rescue provider failure** now leaves a `PROVIDER_FAILED` row (the reservation) instead of no challenge. Everything that
  means "a challenge exists" checks `isIssued()` (`FishRescueChallengeService.owned`, `FishRescueRecoveryStatusSource`,
  `FishRescueReservationService.reserve`). The IT that asserted "no challenge row" now asserts "no issued challenge and one
  `PROVIDER_FAILED` reservation".
* **Account id stays the session principal.** `CurrentPlayer` / `CurrentUserProvider` are unchanged; services look the player up with
  `findByUserId(...)`.

## Tests

* Updated for the new types: auth (4 files, `UserLockoutTest` is now `PlayerLockoutTest`), settings, rewards, codebreak,
  word scramble (3 files), fish rescue (4 files; the reservation test now exercises the merged entity, including `activate`),
  and the integration tests with their fixture SQL.
* Removed with the code they tested: `LeaderboardProjectorTest`, `PlayerStatisticsProjectorTest`.
* New: `PostgresFlywayIT` asserts the schema is exactly the 10 tables plus the view and that the database itself rejects a duplicate
  achievement, a duplicate event credit, a malformed ledger row, a second active run and a parentless attempt.
* `PostgresIntegrationTestSupport` now selects its database through `IntegrationFixtures` like every other IT (Testcontainers by
  default, or `PUZZLEREALM_IT_DATABASE_URL`); `PostgresFlywayIT` and `PlayerRepositoryPostgresIT` mock the Fish Game client.

## Running the integration tests locally without Docker

```bash
PUZZLEREALM_IT_DATABASE_URL=jdbc:postgresql://localhost:5432/puzzlerealm_it \
PUZZLEREALM_IT_DATABASE_USERNAME=... PUZZLEREALM_IT_DATABASE_PASSWORD=... \
./mvnw verify
```

The database must be empty; Flyway builds the schema.
