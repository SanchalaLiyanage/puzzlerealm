# Puzzle Realm schema redesign: 25 tables to 10

**Status: applied** (uncommitted, branch `feat/frontend`). `V27__consolidate_schema.sql` is installed in
`src/main/resources/db/migration` and the Java side is migrated; see [`JPA_CHANGES.md`](JPA_CHANGES.md) for what changed and how it was verified.
The copy in this folder is the same file.

| File | What it is |
|---|---|
| [`V27__consolidate_schema.sql`](V27__consolidate_schema.sql) | The Flyway migration: pre-flight checks, new tables, data copy, verification, drops |
| [`target_schema.sql`](target_schema.sql) | The resulting DDL, dumped from a database migrated V1..V27 |
| [`JPA_CHANGES.md`](JPA_CHANGES.md) | Entity, repository and service changes, as implemented |

The database really has **25** tables (not 26); the extra one is `flyway_schema_history`. Result: **10 tables and 1 view**.

## How it was tested

A scratch PostgreSQL 17 cluster, with the real `V1`..`V26` migrations applied and a seed that puts rows in all 25 tables
(a completed and a pending Fish Rescue reservation, a legacy challenge without a reservation, a redeemed reward, a hidden-from-leaderboard
player with an avatar, consumer marks, and so on).

* `V27` ran in one transaction, left exactly the 10 tables and the view, and every verification block passed.
* Seven deliberately corrupted copies (orphan session, drifted statistics, ledger vs leaderboard mismatch, redemption without a spend row,
  `earned_score` drift, orphan event mark, completed reservation without a challenge) each **aborted in pre-flight with all 25 old tables
  intact**; an eighth (challenge/reservation timestamp mismatch) was added afterwards and checked the same way.
* New constraints were exercised: second active run, second active challenge per run, a challenge whose player is not the run's player,
  an attempt with no parent, a malformed ledger row and a duplicate achievement are all rejected.
* The Java side was migrated afterwards: unit tests unchanged apart from 5 sandbox network errors, 37 integration tests green on PostgreSQL 17,
  and the application boots (Hibernate `validate`) against a populated, migrated database.
* **Not tested:** a copy of your real data. Run it against a restored production backup first (see Runbook).

## 1. Mapping: old table to new table

| # | Old table | New table | How it maps |
|---|---|---|---|
| 1 | `users` | `players` | Columns copied; `users.id` kept as `players.user_id` (UNIQUE), because `AuthResponse.userId` and the session principal use it. `created_at = LEAST(...)`, `updated_at = GREATEST(...)` of user and profile |
| 2 | `player_profiles` | `players` | `id` is the old profile id, so every `player_id` in game data is untouched |
| 3 | `player_settings` | `players` | 7 setting columns with the `SettingsValues.defaults()` defaults; `settings_updated_at` (NULL = never saved). Players with no row get the defaults |
| 4 | `player_avatars` | `players` | `avatar_content_type/size_bytes/sha256/data`, all-or-none CHECK; bytes copied and compared in verification |
| 5 | `external_identities` | `external_identities` (kept) | FK `user_id` re-pointed at `players(user_id)`; redundant `idx_external_identities_user` dropped |
| 6 | `game_sessions` | `game_sessions` (kept) | Gains FK to `players` (there was none), `UNIQUE(id, player_id)`, CHECKs for type/difficulty/status |
| 7 | `game_rounds` | `game_rounds` (kept) | Gains `puzzle JSONB`; `earned_score` becomes `GENERATED ALWAYS AS (base+attempt+time)`; status CHECK |
| 8 | `codebreak_puzzles` | `game_rounds.puzzle` | `{"secretCode","codeLength","createdAt"}` |
| 9 | `word_scramble_puzzles` | `game_rounds.puzzle` | `{"answer","scrambledLetters","difficulty","createdAt"}` |
| 10 | `codebreak_guesses` | `attempts` (`kind=CODEBREAK`) | `detail {"guess","exactMatches","misplacedMatches"}`; `correct = exact = code_length` |
| 11 | `word_scramble_attempts` | `attempts` (`kind=WORD_SCRAMBLE`) | `detail {"answer"}` |
| 12 | `fish_rescue_attempts` | `attempts` (`kind=FISH_RESCUE`) | `detail {"fishCount","resultingStatus","recoveryGranted","newDeadlineAt"}`; `attempt_number` numbered by `created_at` (the old table had none) |
| 13 | `ocean_quest_attempts` | `attempts` (`kind=OCEAN_QUEST`) | `detail {"fishCount"}` |
| 14 | `fish_rescue_challenges` | `challenges` (`kind=FISH_RESCUE`) | `expires_at` -> `deadline_at`, `completed_at` -> `closed_at`; `attempts_used` = number of its attempts |
| 15 | `fish_rescue_challenge_reservations` | `challenges` (same row) | Joined on `source_round_id` (both were already UNIQUE per round): `reservation_token/attempt/updated_at/completed_at`, `lease_expires_at`, `last_failure_code`. A reservation with no challenge yet becomes a row with status `RESERVED` / `PROVIDER_FAILED` and no image or answer |
| 16 | `ocean_quest_challenges` | `challenges` (`kind=OCEAN_QUEST`) | `issued_at` -> `created_at`; `player_id` filled from the run and enforced by a composite FK |
| 17 | `ocean_quest_runs` | `ocean_quest_runs` (kept) | `active_slot` dropped and replaced by partial unique index `(player_id, mission_code) WHERE status='ACTIVE'` |
| 18 | `score_awards` | `point_ledger` | Identical to the EARN ledger row written from the same outbox event (checked field by field in pre-flight), so it is not copied twice |
| 19 | `reward_ledger_entries` | `point_ledger` | EARN rows copied as is |
| 20 | `reward_redemptions` | `point_ledger` (SPEND) | One SPEND row per redemption with `reward_code`; its id is the old redemption id (the API returns it). The old SPEND ledger row is the same fact, so it is not copied twice |
| 21 | `reward_achievement_unlocks` | `player_achievements` | Copied |
| 22 | `ocean_quest_achievements` | `player_achievements` | Copied; `UNIQUE(player_id, code)` |
| 23 | `domain_event_outbox` | `domain_event_outbox` (kept) | + `consumed_by JSONB` |
| 24 | `processed_domain_events` | `domain_event_outbox.consumed_by` | `{"<consumer>": "<instant>"}` per event |
| 25 | `player_game_statistics` | VIEW `player_game_statistics` | Derived from `game_rounds` + `game_sessions`; same name and columns |

## 2. ER diagram

```mermaid
erDiagram
    players ||--o{ external_identities : "user_id = players.user_id"
    players ||--o{ game_sessions : plays
    players ||--o{ ocean_quest_runs : starts
    players ||--o{ challenges : "owns (player_id)"
    players ||--o{ point_ledger : "earns / spends"
    players ||--o{ player_achievements : unlocks
    game_sessions ||--o{ game_rounds : contains
    game_sessions |o--o| game_rounds : "recovery_source_round_id"
    game_sessions ||--o{ challenges : "Fish Rescue (game_session_id, player_id)"
    game_rounds ||--o| challenges : "source_round_id (Fish Rescue, 1:1)"
    game_rounds ||--o{ attempts : "Codebreak / Word Scramble"
    ocean_quest_runs ||--o{ challenges : "run_id, player_id (Ocean Quest)"
    challenges ||--o{ attempts : "Fish Rescue / Ocean Quest"

    players {
        uuid id PK "old player_profiles.id"
        uuid user_id UK "old users.id"
        text email UK
        text username UK
        text password_hash
        text display_name
        int level
        bytea avatar_data "never mapped by JPA"
        bool show_on_leaderboard
    }
    game_sessions {
        uuid id PK
        uuid player_id FK
        text game_type "CODEBREAK WORD_SCRAMBLE FISH_RESCUE"
        text status
        int score
    }
    game_rounds {
        uuid id PK
        uuid game_session_id FK
        int round_number
        text status
        jsonb puzzle "server-side secret"
        int earned_score "generated"
    }
    challenges {
        uuid id PK
        text kind "FISH_RESCUE OCEAN_QUEST"
        uuid player_id FK
        text status
        uuid run_id FK "Ocean Quest"
        uuid source_round_id FK "Fish Rescue"
        uuid reservation_token UK "Fish Rescue"
        int expected_fish_count "server-side secret"
    }
    attempts {
        uuid id PK
        text kind "four games"
        uuid round_id FK
        uuid challenge_id FK
        uuid request_id
        int attempt_number
        jsonb detail
    }
    ocean_quest_runs {
        uuid id PK
        uuid player_id FK
        text mission_code
        text status
        int score
    }
    point_ledger {
        uuid id PK
        uuid player_id FK
        text entry_type "EARN SPEND"
        int points
        text source
        uuid event_id UK
        text reward_code
        timestamptz occurred_at
    }
    player_achievements {
        uuid id PK
        uuid player_id FK
        text code
    }
    external_identities {
        uuid id PK
        uuid user_id FK
        text provider
        text subject
    }
    domain_event_outbox {
        uuid id PK
        text event_type
        text status
        jsonb consumed_by
    }
```

`domain_event_outbox` has no foreign keys (events reference aggregates by id, as before). `point_ledger.event_id` is the outbox event id
by convention, not an FK, so the outbox can be pruned later. `player_game_statistics` is a view over `game_rounds` and `game_sessions`.

## 3. New PostgreSQL DDL

The full DDL with every constraint and index is in [`target_schema.sql`](target_schema.sql) (generated from the migrated test database,
so it cannot drift from what was tested). The same statements, in dependency order and with the data copy, are in sections 2 to 9 of the migration.

How your rules are applied:

1. **Same shape, one table.** Four attempt tables, three challenge/reservation tables, three point tables, two achievement tables and
   four player tables each collapse into one, selected by a `kind` / `source` / `entry_type` column.
2. **JSONB only where nothing filters or joins on it.** `game_rounds.puzzle` and `attempts.detail` are always read with their parent row.
   Everything the code queries, joins or ranks on stays a column: statuses, deadlines, `request_id`, `attempt_number`, `correct`, `player_id`,
   `points`, `source`, `occurred_at`, `event_id`, `reservation_token`, `lease_expires_at`, `show_on_leaderboard`. `consumed_by` is JSONB because it is only read
   by event id.
3. **Integrity.** Foreign keys everywhere (including the previously missing `game_sessions.player_id`). Composite FKs make a challenge's
   `player_id` provably equal to its run's or session's player. UNIQUE: one reward per outbox event (`point_ledger.event_id`), one achievement per
   player (`player_id, code`), one active run per player and mission, one active challenge per run, one challenge per source round, idempotent replay per
   parent (`request_id`) and ordered attempts (`attempt_number`). CHECKs: per-kind shape of `challenges` and `attempts`, ledger shape
   (EARN needs an event, SPEND needs a reward code), enum value lists, avatar all-or-none and size limit, non-negative counters.
   Indexes: partial indexes for the active-session lookup (kept), the Ocean Quest expiry sweep, reservation lease reclaim, hidden players and the
   leaderboard (`point_ledger(source, occurred_at) INCLUDE (player_id, points) WHERE entry_type='EARN'`). Redundant indexes covered by a UNIQUE were dropped.
4. **Derived, not stored.** Points balance and leaderboard totals are `SUM()` over `point_ledger` (the balance already was); per-game statistics are a
   view; `earned_score` is a generated column; `ocean_quest_runs.active_slot` is gone (a partial unique index says the same thing).
5. **Secrets.** `game_rounds.puzzle` (secret code, answer), `challenges.expected_*` and `players.password_hash` / `avatar_data` stay server-side:
   no DTO exposes them (`CodebreakRoundResponse` documents this; `AuthResponse` / `PlayerIdentityResponse` list their fields explicitly), and
   `JPA_CHANGES.md` keeps `avatar_data` out of the `Player` entity and the puzzle behind `GameRound#puzzleOrThrow()` only.
   The database itself does not hide them from anything holding the app's DB credentials; that was already true of the old tables.

## 4. The Flyway migration and rollback

[`V27__consolidate_schema.sql`](V27__consolidate_schema.sql) runs as one transaction (PostgreSQL DDL is transactional), in this order:

0. `LOCK TABLE ... ACCESS EXCLUSIVE` on all 25 tables: a consistent snapshot, no writer can slip in.
1. **Pre-flight**: every case where a row could not be copied without guessing raises an exception (listed below). Nothing has been created yet.
2. Create `players` and copy; alter `game_sessions`, `game_rounds`, `ocean_quest_runs`; create `challenges`, `attempts`, `point_ledger`, `player_achievements`; copy.
3. **Verify while the old tables still exist**: row counts for every merged group, avatar bytes, per-player balances and leaderboard totals, redemptions
   against SPEND rows, marks against outbox keys.
4. Only then `DROP TABLE ... CASCADE` (it removes just the two foreign keys that pointed at `users` / `player_profiles`; the NOTICE lists them), re-point those FKs,
   and create the statistics view.

Pre-flight aborts (message names the count):
`users` != `player_profiles`; sessions pointing at a missing player; a round with both puzzle kinds; `earned_score` != base+attempt+time; a COMPLETED reservation
without a challenge; a challenge created at a different instant than its reservation completed; `active_slot` disagreeing with status; two ACTIVE challenges in a run;
a `score_awards` row without an identical EARN ledger row (or a non-Fish-Rescue EARN row without an award); EARN rows without `event_id`; redemptions and SPEND rows
that do not pair one to one; an achievement present in both tables; consumer marks whose outbox event no longer exists; statistics that differ from what
`game_rounds` implies.

**Rollback.**

* *If V27 fails:* Flyway rolls the transaction back and the old schema is exactly as before; fix the cause (the message says what) and re-run. Nothing to undo.
* *After V27 has committed:* Flyway has no undo for the Community edition, and the old tables are dropped. The real rollback is the backup:
  take `pg_dump -Fc` (or a snapshot / PITR point) **immediately before** deploying, keep it until the Java release has been stable, and restore it
  together with the previous application version. A reverse migration (V28) is possible because every merge keeps its ids
  (players `id`/`user_id`, attempts, challenges, redemptions) but it is not provided: it would need to recreate 19 tables and the SPEND/score_awards
  duplicates, and a tested restore is safer.
* Do not edit V1..V26 and do not edit V27 after it has been applied anywhere; fix forward with V28.
* `target/classes/db/migration/V1__baseline_schema.sql` (a squashed baseline, untracked build output) is not part of `src/`; ignore it, and make sure it
  is not copied into a deploy artifact next to V27.

## 5. JPA and repository changes

See [`JPA_CHANGES.md`](JPA_CHANGES.md): `Player` replaces `User` + `PlayerProfile`; `Attempt` and `Challenge` use single-table inheritance so the six per-game
entities and their repositories keep their names; `PointLedgerEntry`, `PlayerAchievement`; `GameRound.puzzle`; outbox `consumed_by`; statistics become an `@Immutable` view
entity. Dozens of main and test files reference the affected classes (per-concern counts in section 12 of that file).

## 6. Trade-offs, and what could not be merged

**Decisions you made** (asked before any data-affecting assumption):

* Statistics are a view; the migration **aborts** if the stored counters differ from `game_rounds`. A real database with PENDING outbox events will differ, so drain the outbox first.
  `updated_at` is now the last finished round, not the projector time.
* `processed_domain_events` is folded into `domain_event_outbox.consumed_by`; marks for events missing from the outbox abort the migration instead of being dropped.
* `users` and the profile live in one `players` table with both ids kept. The cost: credentials, lockout counters and the leaderboard's player columns share a row, so a careless
  `SELECT *` or entity-to-JSON mapping would leak the hash. Mitigation: explicit DTO records, no `avatar_data`/settings in the entity, and a leaderboard query that lists its columns.

**Merged with a cost:**

* `challenges` has Ocean-Quest-only and Fish-Rescue-only columns (nullable), policed by two CHECKs. Fish Rescue's reservation and challenge are one state machine
  (`RESERVED -> ACTIVE -> COMPLETED|FAILED|EXPIRED`, or `PROVIDER_FAILED`); the Java services change shape (reservation class disappears).
* `status` is a different value set per kind in one column, so the entity maps it as a String per subclass.
* `attempts.detail` and `game_rounds.puzzle` are JSONB: schema-less by nature, so the shape (keys above) is guarded by Java and tests, not by Postgres.
  Reporting on guess contents would need `detail->>'guess'` (acceptable: nobody queries them today).
* `point_ledger` has `reward_code` only for SPEND rows and the CHECK ties the two shapes together. FISH_RESCUE EARN rows (if any exist) are kept for balances and
  excluded from the leaderboard by filtering `source`.
* Merged timestamps: `players.created_at/updated_at` keep the earlier created and later updated of user and profile (the other two values are lost);
  `players.avatar_updated_at` keeps the profile marker (falls back to the avatar row's). Dropped surrogate ids (puzzle ids, reservation ids, SPEND ledger ids,
  `player_settings`/`player_avatars` keys) are referenced by nothing else.

**Could not (or should not) be merged:**

* `domain_event_outbox` stays a table: it is the transactional outbox (claim/lock/retry columns, polled by status), a different lifecycle from everything else.
* `ocean_quest_runs` stays separate from `game_sessions`: the shapes diverge (mission, streaks, challenge counts vs lives, difficulty, recovery), and the V20 design
  deliberately keeps Ocean Quest out of the session logic that drives Fish Rescue recovery and `findTopByPlayerIdAndStatusIn...`. Folding them in would add several nullable columns and
  force every session query to filter by game. That is the next table to remove if you need 9.
* `external_identities` stays: `(provider, subject)` must be unique and looked up by value, which rules out JSONB, and one column per provider would block adding a second provider.
* `game_sessions` and `game_rounds` stay two tables (1:N with their own lifecycles and optimistic-lock versions).

**Derivable but deliberately left stored** (each is a hot-path counter updated under optimistic locking; derive them later if you accept a `count(*)` per submit):
`game_rounds.attempts_used`, `game_sessions.score` / `current_round_number`, `ocean_quest_runs.finished_challenges/correct_count/score/current_streak`.

**Other notes**

* New unique constraints that old data might violate (and will abort the migration if so): one ACTIVE challenge per run, `(challenge_id, attempt_number)`,
  `finished_challenges <= total_challenges`.
* A role/SQL permission split (the app role cannot read `puzzle` / `password_hash` directly) would be stronger than the DTO convention, but needs a separate reporting role; not done.

## 7. Runbook for applying it

1. Restore last night's production dump into a scratch database and run `psql -1 -f V27__consolidate_schema.sql` against it. Read any `preflight:` message.
2. Stop the app, wait until `select count(*) from domain_event_outbox where status in ('PENDING','PROCESSING')` is 0, take a `pg_dump -Fc`.
3. The Java side and `V27` are already in the working tree; commit them together and run `./mvnw verify` against Postgres.
4. Deploy the new build (Flyway applies V27 on start). Keep the dump until the release is stable.
