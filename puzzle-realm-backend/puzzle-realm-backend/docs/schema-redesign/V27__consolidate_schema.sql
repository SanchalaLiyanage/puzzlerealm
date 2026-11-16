-- =====================================================================================================================
-- V27: consolidate 25 tables into 10.
--
--   KEPT (altered in place)   game_sessions, game_rounds, ocean_quest_runs, external_identities, domain_event_outbox
--   NEW                       players, attempts, challenges, point_ledger, player_achievements
--   REPLACED BY A VIEW        player_game_statistics
--   DROPPED (data copied)     users, player_profiles, player_settings, player_avatars, codebreak_puzzles,
--                             word_scramble_puzzles, codebreak_guesses, word_scramble_attempts,
--                             fish_rescue_attempts, ocean_quest_attempts, fish_rescue_challenges,
--                             fish_rescue_challenge_reservations, ocean_quest_challenges, score_awards,
--                             reward_ledger_entries, reward_redemptions, reward_achievement_unlocks,
--                             ocean_quest_achievements, processed_domain_events
--
-- Flyway runs this file in ONE transaction on PostgreSQL: any failed check below (RAISE EXCEPTION) rolls the whole
-- migration back and leaves the old schema untouched. Nothing is dropped before every check has passed.
-- Run it with the application stopped and the outbox drained (no PENDING / PROCESSING rows) - see README.
-- =====================================================================================================================

-- ---------------------------------------------------------------------------------------------------------------
-- 0. Freeze writers so the copy is a consistent snapshot.
-- ---------------------------------------------------------------------------------------------------------------
LOCK TABLE users, player_profiles, player_settings, player_avatars, external_identities,
    game_sessions, game_rounds, codebreak_puzzles, codebreak_guesses,
    word_scramble_puzzles, word_scramble_attempts,
    fish_rescue_challenges, fish_rescue_challenge_reservations, fish_rescue_attempts,
    ocean_quest_runs, ocean_quest_challenges, ocean_quest_attempts, ocean_quest_achievements,
    score_awards, reward_ledger_entries, reward_redemptions, reward_achievement_unlocks,
    player_game_statistics, processed_domain_events, domain_event_outbox
    IN ACCESS EXCLUSIVE MODE;

-- ---------------------------------------------------------------------------------------------------------------
-- 1. Pre-flight: refuse to start if any row cannot be represented in the new schema without guessing.
-- ---------------------------------------------------------------------------------------------------------------
DO $$
DECLARE
    n BIGINT;
BEGIN
    -- identity
    IF (SELECT count(*) FROM users) <> (SELECT count(*) FROM player_profiles) THEN
        RAISE EXCEPTION 'preflight: users (%) and player_profiles (%) differ; every user needs exactly one profile',
            (SELECT count(*) FROM users), (SELECT count(*) FROM player_profiles);
    END IF;
    SELECT count(*) INTO n FROM game_sessions s WHERE NOT EXISTS (SELECT 1 FROM player_profiles p WHERE p.id = s.player_id);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % game_sessions rows point at a player that does not exist (game_sessions.player_id had no FK)', n;
    END IF;

    -- rounds / puzzles
    SELECT count(*) INTO n FROM codebreak_puzzles c JOIN word_scramble_puzzles w USING (game_round_id);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % rounds have both a codebreak and a word-scramble puzzle', n;
    END IF;
    SELECT count(*) INTO n FROM game_rounds
     WHERE earned_score IS DISTINCT FROM (base_score + attempt_bonus + time_bonus);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % game_rounds rows have an earned_score that is not base+attempt+time; it cannot become a derived column', n;
    END IF;

    -- fish rescue reservations that finished without producing a challenge would lose their only record
    SELECT count(*) INTO n FROM fish_rescue_challenge_reservations r
     WHERE r.status = 'COMPLETED'
       AND NOT EXISTS (SELECT 1 FROM fish_rescue_challenges c WHERE c.source_round_id = r.source_round_id);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % COMPLETED reservations have no challenge', n;
    END IF;

    -- a challenge is created in the same instant its reservation completes, so merged rows keep the reservation's
    -- created_at and reservation_completed_at; refuse if that is not true, because the challenge's own created_at would be lost
    SELECT count(*) INTO n FROM fish_rescue_challenges c
      JOIN fish_rescue_challenge_reservations r ON r.source_round_id = c.source_round_id
     WHERE r.completed_at IS DISTINCT FROM c.created_at;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % Fish Rescue challenges were created at a different instant than their reservation completed', n;
    END IF;

    -- ocean quest: the active_slot column is replaced by a partial unique index, so it must already be consistent
    SELECT count(*) INTO n FROM ocean_quest_runs
     WHERE (status = 'ACTIVE') <> (active_slot IS NOT NULL);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % ocean_quest_runs rows have an active_slot that disagrees with their status', n;
    END IF;
    SELECT count(*) INTO n FROM (SELECT run_id FROM ocean_quest_challenges WHERE status = 'ACTIVE'
                                 GROUP BY run_id HAVING count(*) > 1) d;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % ocean quest runs have more than one ACTIVE challenge', n;
    END IF;

    -- points: score_awards (leaderboard) and reward_ledger_entries (balance) must describe the same awards,
    -- otherwise merging them would silently change someone's balance or rank.
    SELECT count(*) INTO n FROM score_awards a
     WHERE NOT EXISTS (SELECT 1 FROM reward_ledger_entries l WHERE l.event_id = a.event_id AND l.entry_type = 'EARN'
                          AND l.player_id = a.player_id AND l.points = a.points
                          AND l.source = a.game_type AND l.occurred_at = a.awarded_at);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % score_awards rows have no identical EARN row in reward_ledger_entries', n;
    END IF;
    SELECT count(*) INTO n FROM reward_ledger_entries l
     WHERE l.entry_type = 'EARN' AND l.source <> 'FISH_RESCUE'
       AND NOT EXISTS (SELECT 1 FROM score_awards a WHERE a.event_id = l.event_id);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % EARN ledger rows (non Fish Rescue) have no score_awards row', n;
    END IF;
    SELECT count(*) INTO n FROM reward_ledger_entries WHERE entry_type = 'EARN' AND event_id IS NULL;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % EARN ledger rows have no event_id', n;
    END IF;

    -- redemptions <-> SPEND ledger rows must pair one to one (same player, cost and instant)
    IF (SELECT count(*) FROM reward_redemptions) <> (SELECT count(*) FROM reward_ledger_entries WHERE entry_type = 'SPEND') THEN
        RAISE EXCEPTION 'preflight: reward_redemptions (%) and SPEND ledger rows (%) differ in number',
            (SELECT count(*) FROM reward_redemptions), (SELECT count(*) FROM reward_ledger_entries WHERE entry_type = 'SPEND');
    END IF;
    SELECT count(*) INTO n FROM (
        SELECT player_id, cost AS pts, redeemed_at AS at, count(*) c FROM reward_redemptions GROUP BY 1, 2, 3
        EXCEPT
        SELECT player_id, points, occurred_at, count(*) FROM reward_ledger_entries WHERE entry_type = 'SPEND' GROUP BY 1, 2, 3) d;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % redemption groups cannot be paired with a SPEND ledger row', n;
    END IF;

    -- achievements: the two code spaces must not collide
    SELECT count(*) INTO n FROM reward_achievement_unlocks r JOIN ocean_quest_achievements o
        ON o.player_id = r.player_id AND o.code = r.code;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % achievements exist in both achievement tables', n;
    END IF;

    -- event marks can only be folded into outbox rows that still exist
    SELECT count(*) INTO n FROM processed_domain_events p
     WHERE NOT EXISTS (SELECT 1 FROM domain_event_outbox o WHERE o.id = p.event_id);
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % processed_domain_events rows reference an outbox event that no longer exists', n;
    END IF;

    -- statistics: the view replaces the counter table only if it reproduces the stored numbers exactly
    SELECT count(*) INTO n FROM (
        SELECT s.player_id, s.game_type,
               count(*) FILTER (WHERE r.status IN ('SOLVED','FAILED')) AS played,
               count(*) FILTER (WHERE r.status = 'SOLVED') AS won,
               count(*) FILTER (WHERE r.status = 'FAILED') AS lost,
               COALESCE(sum(r.earned_score) FILTER (WHERE r.status = 'SOLVED'), 0) AS total,
               COALESCE(max(r.earned_score) FILTER (WHERE r.status = 'SOLVED'), 0) AS best
          FROM game_rounds r JOIN game_sessions s ON s.id = r.game_session_id
         WHERE r.status IN ('SOLVED','FAILED') GROUP BY s.player_id, s.game_type
        EXCEPT
        SELECT player_id, game_type, games_played, games_won, games_lost, total_score, best_score
          FROM player_game_statistics WHERE games_played > 0) d;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: player_game_statistics does not match game_rounds for % (player, game) pairs. Drain the outbox (all events COMPLETED) and re-run, or inspect the difference first', n;
    END IF;
    SELECT count(*) INTO n FROM (
        SELECT player_id, game_type, games_played, games_won, games_lost, total_score, best_score
          FROM player_game_statistics WHERE games_played > 0
        EXCEPT
        SELECT s.player_id, s.game_type,
               count(*) FILTER (WHERE r.status IN ('SOLVED','FAILED')),
               count(*) FILTER (WHERE r.status = 'SOLVED'),
               count(*) FILTER (WHERE r.status = 'FAILED'),
               COALESCE(sum(r.earned_score) FILTER (WHERE r.status = 'SOLVED'), 0),
               COALESCE(max(r.earned_score) FILTER (WHERE r.status = 'SOLVED'), 0)
          FROM game_rounds r JOIN game_sessions s ON s.id = r.game_session_id
         WHERE r.status IN ('SOLVED','FAILED') GROUP BY s.player_id, s.game_type) d;
    IF n > 0 THEN
        RAISE EXCEPTION 'preflight: % stored statistics rows have no matching derived row', n;
    END IF;
END $$;

-- ---------------------------------------------------------------------------------------------------------------
-- 2. players  =  users + player_profiles + player_settings + player_avatars
--    id is the old player_profiles.id (every game table already points at it); user_id is the old users.id, which the
--    API still returns as AuthResponse.userId and the session still carries. Avatar bytes live in the row but the JPA
--    entity never maps avatar_data; they are read and written with explicit queries (see README).
-- ---------------------------------------------------------------------------------------------------------------
CREATE TABLE players (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    -- account / credentials (never serialised to the client; the auth DTOs list their fields explicitly)
    email VARCHAR(254) NOT NULL,
    username VARCHAR(32) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('PLAYER','ADMIN')),
    enabled BOOLEAN NOT NULL,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0 CHECK (failed_login_attempts >= 0),
    locked_until TIMESTAMP WITH TIME ZONE,
    -- profile
    display_name VARCHAR(32) NOT NULL,
    avatar_key VARCHAR(32) NOT NULL,
    level INTEGER NOT NULL CHECK (level >= 1),
    experience_points BIGINT NOT NULL CHECK (experience_points >= 0),
    -- uploaded picture (NULL = none, fall back to avatar_key)
    avatar_updated_at TIMESTAMP WITH TIME ZONE,
    avatar_content_type VARCHAR(32),
    avatar_size_bytes INTEGER,
    avatar_sha256 VARCHAR(64),
    avatar_data BYTEA,
    -- settings (defaults are SettingsValues.defaults(); settings_updated_at NULL = never saved)
    text_size VARCHAR(8) NOT NULL DEFAULT 'MEDIUM' CHECK (text_size IN ('SMALL','MEDIUM','LARGE')),
    reduced_motion BOOLEAN NOT NULL DEFAULT FALSE,
    preferred_difficulty VARCHAR(8) NOT NULL DEFAULT 'EASY' CHECK (preferred_difficulty IN ('EASY','MEDIUM','HARD')),
    reward_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    leaderboard_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    weekly_digest BOOLEAN NOT NULL DEFAULT FALSE,
    show_on_leaderboard BOOLEAN NOT NULL DEFAULT TRUE,
    settings_updated_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_players_user UNIQUE (user_id),
    CONSTRAINT uk_players_email UNIQUE (email),
    CONSTRAINT uk_players_username UNIQUE (username),
    CONSTRAINT ck_players_avatar CHECK (
        (avatar_data IS NULL AND avatar_content_type IS NULL AND avatar_size_bytes IS NULL AND avatar_sha256 IS NULL)
        OR (avatar_data IS NOT NULL AND avatar_updated_at IS NOT NULL AND avatar_sha256 IS NOT NULL
            AND avatar_content_type IN ('image/jpeg','image/png','image/webp')
            AND avatar_size_bytes BETWEEN 1 AND 2097152))
);
-- The leaderboard anti-joins on hidden players only.
CREATE INDEX idx_players_hidden ON players(id) WHERE show_on_leaderboard = FALSE;

INSERT INTO players (id, user_id, email, username, password_hash, role, enabled, failed_login_attempts, locked_until,
                     display_name, avatar_key, level, experience_points,
                     avatar_updated_at, avatar_content_type, avatar_size_bytes, avatar_sha256, avatar_data,
                     text_size, reduced_motion, preferred_difficulty, reward_alerts, leaderboard_alerts, weekly_digest,
                     show_on_leaderboard, settings_updated_at, created_at, updated_at)
SELECT p.id, u.id, u.email, u.username, u.password_hash, u.role, u.enabled, u.failed_login_attempts, u.locked_until,
       p.display_name, p.avatar_key, p.level, p.experience_points,
       CASE WHEN a.player_id IS NULL THEN p.avatar_updated_at ELSE COALESCE(p.avatar_updated_at, a.updated_at) END,
       a.content_type, a.size_bytes, a.sha256, a.data,
       COALESCE(s.text_size, 'MEDIUM'), COALESCE(s.reduced_motion, FALSE), COALESCE(s.preferred_difficulty, 'EASY'),
       COALESCE(s.reward_alerts, TRUE), COALESCE(s.leaderboard_alerts, TRUE), COALESCE(s.weekly_digest, FALSE),
       COALESCE(s.show_on_leaderboard, TRUE), s.updated_at,
       LEAST(u.created_at, p.created_at), GREATEST(u.updated_at, p.updated_at)
  FROM player_profiles p
  JOIN users u ON u.id = p.user_id
  LEFT JOIN player_settings s ON s.player_id = p.id
  LEFT JOIN player_avatars a ON a.player_id = p.id;

-- ---------------------------------------------------------------------------------------------------------------
-- 3. game_sessions / game_rounds (kept) gain the checks and the puzzle data that used to live in 2 more tables.
-- ---------------------------------------------------------------------------------------------------------------
ALTER TABLE game_sessions ADD CONSTRAINT uk_game_sessions_id_player UNIQUE (id, player_id);
ALTER TABLE game_sessions ADD CONSTRAINT ck_game_sessions_type CHECK (game_type IN ('CODEBREAK','WORD_SCRAMBLE','FISH_RESCUE'));
ALTER TABLE game_sessions ADD CONSTRAINT ck_game_sessions_difficulty CHECK (difficulty IN ('EASY','MEDIUM','HARD'));
ALTER TABLE game_sessions ADD CONSTRAINT ck_game_sessions_status
    CHECK (status IN ('PREPARING','ACTIVE','RECOVERY_PENDING','COMPLETED','FAILED','ABANDONED'));
ALTER TABLE game_sessions ADD CONSTRAINT fk_game_sessions_player FOREIGN KEY (player_id) REFERENCES players(id);

ALTER TABLE game_rounds ADD CONSTRAINT ck_game_rounds_status
    CHECK (status IN ('PREPARING','ACTIVE','SOLVED','EXPIRED','FAILED'));
ALTER TABLE game_rounds ADD CONSTRAINT ck_game_rounds_bonus CHECK (bonus_attempts >= 0);

-- Server-side only puzzle data (secret code / answer). Never selected into a DTO; see README "secrets".
--   CODEBREAK     {"secretCode","codeLength","createdAt"}
--   WORD_SCRAMBLE {"answer","scrambledLetters","difficulty","createdAt"}
ALTER TABLE game_rounds ADD COLUMN puzzle JSONB;
ALTER TABLE game_rounds ADD CONSTRAINT ck_game_rounds_puzzle CHECK (puzzle IS NULL OR jsonb_typeof(puzzle) = 'object');

UPDATE game_rounds g
   SET puzzle = jsonb_build_object('secretCode', c.secret_code, 'codeLength', c.code_length,
                                   'createdAt', to_char(c.created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"'))
  FROM codebreak_puzzles c WHERE c.game_round_id = g.id;
UPDATE game_rounds g
   SET puzzle = jsonb_build_object('answer', w.answer, 'scrambledLetters', w.scrambled_letters, 'difficulty', w.difficulty,
                                   'createdAt', to_char(w.created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"'))
  FROM word_scramble_puzzles w WHERE w.game_round_id = g.id;

-- earned_score is always base + attempt bonus + time bonus (checked in pre-flight), so it becomes a derived column.
ALTER TABLE game_rounds DROP COLUMN earned_score;
ALTER TABLE game_rounds ADD COLUMN earned_score INTEGER GENERATED ALWAYS AS (base_score + attempt_bonus + time_bonus) STORED;

-- ---------------------------------------------------------------------------------------------------------------
-- 4. ocean_quest_runs (kept): active_slot becomes a partial unique index.
-- ---------------------------------------------------------------------------------------------------------------
ALTER TABLE ocean_quest_runs ADD CONSTRAINT uk_ocean_quest_runs_id_player UNIQUE (id, player_id);
ALTER TABLE ocean_quest_runs ADD CONSTRAINT ck_ocean_quest_runs_progress CHECK (finished_challenges <= total_challenges);
ALTER TABLE ocean_quest_runs DROP COLUMN active_slot;   -- also drops uk_ocean_quest_active_slot
CREATE UNIQUE INDEX uk_ocean_quest_one_active_run ON ocean_quest_runs(player_id, mission_code) WHERE status = 'ACTIVE';

-- ---------------------------------------------------------------------------------------------------------------
-- 5. challenges  =  fish_rescue_challenges + fish_rescue_challenge_reservations + ocean_quest_challenges
--    One row per Fish API puzzle. A Fish Rescue reservation and the challenge it later becomes are ONE row
--    (RESERVED / PROVIDER_FAILED -> ACTIVE -> COMPLETED | FAILED | EXPIRED); both were already 1:1 on source_round_id.
--    expected_* are server-side answers and are never put in a DTO.
-- ---------------------------------------------------------------------------------------------------------------
CREATE TABLE challenges (
    id UUID PRIMARY KEY,
    kind VARCHAR(16) NOT NULL CHECK (kind IN ('FISH_RESCUE','OCEAN_QUEST')),
    player_id UUID NOT NULL REFERENCES players(id),
    status VARCHAR(16) NOT NULL,
    image_url VARCHAR(2048),
    expected_fish_count INTEGER CHECK (expected_fish_count >= 0),
    expected_chest_count INTEGER CHECK (expected_chest_count >= 0),
    attempts_used INTEGER NOT NULL DEFAULT 0 CHECK (attempts_used >= 0),
    max_attempts INTEGER CHECK (max_attempts > 0),                       -- Ocean Quest only
    earned_points INTEGER NOT NULL DEFAULT 0 CHECK (earned_points >= 0), -- Ocean Quest only
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,                        -- Ocean Quest issued_at; Fish Rescue: when the row (reservation) was created
    deadline_at TIMESTAMP WITH TIME ZONE,                                -- deadline_at / expires_at
    closed_at TIMESTAMP WITH TIME ZONE,                                  -- closed_at / completed_at
    -- Ocean Quest context
    run_id UUID,
    position INTEGER CHECK (position >= 0),
    -- Fish Rescue context
    game_session_id UUID,
    source_round_id UUID REFERENCES game_rounds(id),
    reward_applied_at TIMESTAMP WITH TIME ZONE,
    -- Fish Rescue reservation (lease on the external Fish Game API call)
    reservation_token UUID,
    reservation_attempt INTEGER CHECK (reservation_attempt > 0),
    reservation_updated_at TIMESTAMP WITH TIME ZONE,
    reservation_completed_at TIMESTAMP WITH TIME ZONE,
    lease_expires_at TIMESTAMP WITH TIME ZONE,
    last_failure_code VARCHAR(64),
    CONSTRAINT fk_challenges_run FOREIGN KEY (run_id, player_id) REFERENCES ocean_quest_runs(id, player_id),
    CONSTRAINT fk_challenges_session FOREIGN KEY (game_session_id, player_id) REFERENCES game_sessions(id, player_id),
    CONSTRAINT uk_challenges_run_position UNIQUE (run_id, position),
    CONSTRAINT uk_challenges_source_round UNIQUE (source_round_id),
    CONSTRAINT uk_challenges_reservation_token UNIQUE (reservation_token),
    CONSTRAINT ck_challenges_deadline CHECK (deadline_at IS NULL OR deadline_at > created_at),
    CONSTRAINT ck_challenges_ocean CHECK (kind <> 'OCEAN_QUEST' OR (
        status IN ('ACTIVE','SOLVED','FAILED','TIMED_OUT')
        AND run_id IS NOT NULL AND position IS NOT NULL AND max_attempts IS NOT NULL
        AND image_url IS NOT NULL AND expected_fish_count IS NOT NULL AND expected_chest_count IS NOT NULL
        AND deadline_at IS NOT NULL
        AND game_session_id IS NULL AND source_round_id IS NULL AND reward_applied_at IS NULL
        AND reservation_token IS NULL AND lease_expires_at IS NULL)),
    CONSTRAINT ck_challenges_rescue CHECK (kind <> 'FISH_RESCUE' OR (
        status IN ('RESERVED','PROVIDER_FAILED','ACTIVE','COMPLETED','FAILED','EXPIRED')
        AND game_session_id IS NOT NULL AND source_round_id IS NOT NULL
        AND run_id IS NULL AND position IS NULL AND max_attempts IS NULL
        AND ((status IN ('RESERVED','PROVIDER_FAILED')
              AND reservation_token IS NOT NULL AND lease_expires_at IS NOT NULL
              AND image_url IS NULL AND expected_fish_count IS NULL AND expected_chest_count IS NULL AND deadline_at IS NULL)
             OR (status NOT IN ('RESERVED','PROVIDER_FAILED')
              AND image_url IS NOT NULL AND expected_fish_count IS NOT NULL AND expected_chest_count IS NOT NULL
              AND deadline_at IS NOT NULL)))),
    CONSTRAINT ck_challenges_reward CHECK (reward_applied_at IS NULL OR status = 'COMPLETED')
);
CREATE INDEX idx_challenges_player ON challenges(player_id, kind);
CREATE INDEX idx_challenges_session ON challenges(game_session_id) WHERE game_session_id IS NOT NULL;
-- Ocean Quest: the expiry sweeper and "one open challenge per run".
CREATE INDEX idx_challenges_ocean_overdue ON challenges(deadline_at) WHERE kind = 'OCEAN_QUEST' AND status = 'ACTIVE';
CREATE UNIQUE INDEX uk_challenges_one_active_per_run ON challenges(run_id) WHERE kind = 'OCEAN_QUEST' AND status = 'ACTIVE';
-- Fish Rescue: reclaiming expired reservation leases.
CREATE INDEX idx_challenges_reservation_lease ON challenges(lease_expires_at) WHERE status = 'RESERVED';

-- Ocean Quest challenges (player comes from the run).
INSERT INTO challenges (id, kind, player_id, status, image_url, expected_fish_count, expected_chest_count,
                        attempts_used, max_attempts, earned_points, created_at, deadline_at, closed_at, run_id, position)
SELECT c.id, 'OCEAN_QUEST', r.player_id, c.status, c.image_url, c.expected_fish_count, c.expected_chest_count,
       c.attempts_used, c.max_attempts, c.earned_points, c.issued_at, c.deadline_at, c.closed_at, c.run_id, c.position
  FROM ocean_quest_challenges c JOIN ocean_quest_runs r ON r.id = c.run_id;

-- Fish Rescue: challenge and reservation joined on source_round_id (either side may be missing).
INSERT INTO challenges (id, kind, player_id, status, image_url, expected_fish_count, expected_chest_count,
                        attempts_used, created_at, deadline_at, closed_at, game_session_id, source_round_id, reward_applied_at,
                        reservation_token, reservation_attempt, reservation_updated_at,
                        reservation_completed_at, lease_expires_at, last_failure_code)
SELECT COALESCE(c.id, r.id), 'FISH_RESCUE', COALESCE(c.player_id, r.player_id),
       COALESCE(c.status, r.status),
       c.image_url, c.expected_fish_count, c.expected_chest_count,
       (SELECT count(*) FROM fish_rescue_attempts a WHERE a.challenge_id = c.id),
       COALESCE(r.created_at, c.created_at), c.expires_at, c.completed_at,
       COALESCE(c.game_session_id, r.game_session_id), COALESCE(c.source_round_id, r.source_round_id), c.reward_applied_at,
       r.reservation_token, r.attempt_number, r.updated_at, r.completed_at, r.lease_expires_at, r.last_failure_code
  FROM fish_rescue_challenges c
  FULL OUTER JOIN fish_rescue_challenge_reservations r ON r.source_round_id = c.source_round_id;

-- ---------------------------------------------------------------------------------------------------------------
-- 6. attempts  =  codebreak_guesses + word_scramble_attempts + fish_rescue_attempts + ocean_quest_attempts
--    Exactly one parent, fixed by kind: a round (Codebreak / Word Scramble) or a challenge (Fish Rescue / Ocean Quest).
--    kind is the JPA discriminator, so each game keeps its own typed entity and repository.
--    detail holds the per-game payload, which is only ever read back with its row:
--      Codebreak     {"guess","exactMatches","misplacedMatches"}
--      Word Scramble {"answer"}
--      Fish Rescue   {"fishCount","resultingStatus","recoveryGranted","newDeadlineAt"}
--      Ocean Quest   {"fishCount"}
-- ---------------------------------------------------------------------------------------------------------------
CREATE TABLE attempts (
    id UUID PRIMARY KEY,
    kind VARCHAR(16) NOT NULL CHECK (kind IN ('CODEBREAK','WORD_SCRAMBLE','FISH_RESCUE','OCEAN_QUEST')),
    round_id UUID REFERENCES game_rounds(id),
    challenge_id UUID REFERENCES challenges(id),
    request_id UUID NOT NULL,
    attempt_number INTEGER NOT NULL CHECK (attempt_number > 0),
    correct BOOLEAN NOT NULL,
    detail JSONB NOT NULL CHECK (jsonb_typeof(detail) = 'object'),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_attempts_parent CHECK (
        (kind IN ('CODEBREAK','WORD_SCRAMBLE') AND round_id IS NOT NULL AND challenge_id IS NULL)
        OR (kind IN ('FISH_RESCUE','OCEAN_QUEST') AND challenge_id IS NOT NULL AND round_id IS NULL)),
    -- Idempotent replay and ordering per parent. NULL parents never collide, so one set serves all four games.
    CONSTRAINT uk_attempts_round_request UNIQUE (round_id, request_id),
    CONSTRAINT uk_attempts_round_number UNIQUE (round_id, attempt_number),
    CONSTRAINT uk_attempts_challenge_request UNIQUE (challenge_id, request_id),
    CONSTRAINT uk_attempts_challenge_number UNIQUE (challenge_id, attempt_number)
);

INSERT INTO attempts (id, kind, round_id, request_id, attempt_number, correct, detail, created_at)
SELECT g.id, 'CODEBREAK', g.round_id, g.request_id, g.attempt_number,
       COALESCE(g.exact_matches = p.code_length, FALSE),
       jsonb_build_object('guess', g.guess_value, 'exactMatches', g.exact_matches, 'misplacedMatches', g.misplaced_matches),
       g.created_at
  FROM codebreak_guesses g LEFT JOIN codebreak_puzzles p ON p.game_round_id = g.round_id;

INSERT INTO attempts (id, kind, round_id, request_id, attempt_number, correct, detail, created_at)
SELECT id, 'WORD_SCRAMBLE', round_id, request_id, attempt_number, correct, jsonb_build_object('answer', submitted_answer), created_at
  FROM word_scramble_attempts;

INSERT INTO attempts (id, kind, challenge_id, request_id, attempt_number, correct, detail, created_at)
SELECT a.id, 'FISH_RESCUE', a.challenge_id, a.request_id,
       row_number() OVER (PARTITION BY a.challenge_id ORDER BY a.created_at, a.id),   -- fish_rescue_attempts had no number
       a.correct,
       jsonb_build_object('fishCount', a.submitted_fish_count, 'resultingStatus', a.resulting_status,
                          'recoveryGranted', a.recovery_granted,
                          'newDeadlineAt', CASE WHEN a.new_deadline_at IS NULL THEN NULL
                                                ELSE to_char(a.new_deadline_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"') END),
       a.created_at
  FROM fish_rescue_attempts a;

INSERT INTO attempts (id, kind, challenge_id, request_id, attempt_number, correct, detail, created_at)
SELECT id, 'OCEAN_QUEST', challenge_id, request_id, attempt_number, correct, jsonb_build_object('fishCount', submitted_fish_count), created_at
  FROM ocean_quest_attempts;

-- ---------------------------------------------------------------------------------------------------------------
-- 7. point_ledger  =  reward_ledger_entries + score_awards + reward_redemptions
--    EARN rows were written twice (once for the leaderboard, once for the balance) from the same outbox event; one row
--    now serves both. A redemption and its SPEND row are one row (reward_code set, id = the old redemption id because
--    the API returns it). The balance and every ranking are derived with SUM() over this table.
-- ---------------------------------------------------------------------------------------------------------------
CREATE TABLE point_ledger (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id),
    entry_type VARCHAR(16) NOT NULL CHECK (entry_type IN ('EARN','SPEND')),
    points INTEGER NOT NULL CHECK (points > 0),
    source VARCHAR(32) NOT NULL,         -- EARN: the game that awarded the points; SPEND: 'REDEMPTION'
    event_id UUID,                       -- EARN: the outbox event; one delivery credits at most once
    reward_code VARCHAR(32),             -- SPEND: the RewardItem bought
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_point_ledger_event UNIQUE (event_id),
    CONSTRAINT ck_point_ledger_shape CHECK (
        (entry_type = 'EARN' AND event_id IS NOT NULL AND reward_code IS NULL
            AND source IN ('CODEBREAK','WORD_SCRAMBLE','FISH_RESCUE','OCEAN_QUEST'))
        OR (entry_type = 'SPEND' AND event_id IS NULL AND reward_code IS NOT NULL AND source = 'REDEMPTION'))
);
-- Leaderboard: SUM(points) per player for one game or all games inside a time window, EARN rows only.
CREATE INDEX idx_point_ledger_board ON point_ledger(source, occurred_at) INCLUDE (player_id, points) WHERE entry_type = 'EARN';
CREATE INDEX idx_point_ledger_board_time ON point_ledger(occurred_at) INCLUDE (player_id, points, source) WHERE entry_type = 'EARN';
CREATE INDEX idx_point_ledger_player ON point_ledger(player_id, entry_type);
CREATE INDEX idx_point_ledger_redemptions ON point_ledger(player_id, occurred_at DESC) WHERE entry_type = 'SPEND';

INSERT INTO point_ledger (id, player_id, entry_type, points, source, event_id, occurred_at)
SELECT id, player_id, entry_type, points, source, event_id, occurred_at
  FROM reward_ledger_entries WHERE entry_type = 'EARN';

-- Each redemption already has exactly one SPEND row with the same player, cost and instant (checked in pre-flight), so the
-- redemption IS the SPEND row from now on.
INSERT INTO point_ledger (id, player_id, entry_type, points, source, reward_code, occurred_at)
SELECT r.id, r.player_id, 'SPEND', r.cost, 'REDEMPTION', r.reward_code, r.redeemed_at
  FROM reward_redemptions r;

-- ---------------------------------------------------------------------------------------------------------------
-- 8. player_achievements  =  reward_achievement_unlocks + ocean_quest_achievements
-- ---------------------------------------------------------------------------------------------------------------
CREATE TABLE player_achievements (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id),
    code VARCHAR(40) NOT NULL,
    unlocked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_player_achievements UNIQUE (player_id, code)
);
INSERT INTO player_achievements (id, player_id, code, unlocked_at)
SELECT id, player_id, code, unlocked_at FROM reward_achievement_unlocks
UNION ALL
SELECT id, player_id, code, unlocked_at FROM ocean_quest_achievements;

-- ---------------------------------------------------------------------------------------------------------------
-- 9. domain_event_outbox (kept) absorbs processed_domain_events as consumed_by = {"<consumer>": "<instant>"}.
-- ---------------------------------------------------------------------------------------------------------------
ALTER TABLE domain_event_outbox ADD COLUMN consumed_by JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE domain_event_outbox ADD CONSTRAINT ck_outbox_consumed_by CHECK (jsonb_typeof(consumed_by) = 'object');
UPDATE domain_event_outbox o
   SET consumed_by = m.marks
  FROM (SELECT event_id,
               jsonb_object_agg(consumer, to_char(processed_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"')) AS marks
          FROM processed_domain_events GROUP BY event_id) m
 WHERE m.event_id = o.id;

-- ---------------------------------------------------------------------------------------------------------------
-- 10. Verify the copy while the old tables still exist. Any failure aborts and rolls everything back.
-- ---------------------------------------------------------------------------------------------------------------
DO $$
DECLARE
    expected BIGINT;
    actual BIGINT;
BEGIN
    IF (SELECT count(*) FROM players) <> (SELECT count(*) FROM users) THEN
        RAISE EXCEPTION 'verify: players % <> users %', (SELECT count(*) FROM players), (SELECT count(*) FROM users);
    END IF;
    IF (SELECT count(*) FROM players WHERE avatar_data IS NOT NULL) <> (SELECT count(*) FROM player_avatars) THEN
        RAISE EXCEPTION 'verify: avatar rows differ';
    END IF;
    IF (SELECT count(*) FROM players p JOIN player_avatars a ON a.player_id = p.id
         WHERE p.avatar_data IS DISTINCT FROM a.data OR p.avatar_sha256 IS DISTINCT FROM a.sha256) > 0 THEN
        RAISE EXCEPTION 'verify: avatar bytes differ';
    END IF;
    IF (SELECT count(*) FROM players WHERE settings_updated_at IS NOT NULL) <> (SELECT count(*) FROM player_settings) THEN
        RAISE EXCEPTION 'verify: settings rows differ';
    END IF;

    IF (SELECT count(*) FROM game_rounds WHERE puzzle IS NOT NULL)
       <> (SELECT count(*) FROM codebreak_puzzles) + (SELECT count(*) FROM word_scramble_puzzles) THEN
        RAISE EXCEPTION 'verify: puzzle count differs';
    END IF;

    expected := (SELECT count(*) FROM codebreak_guesses) + (SELECT count(*) FROM word_scramble_attempts)
              + (SELECT count(*) FROM fish_rescue_attempts) + (SELECT count(*) FROM ocean_quest_attempts);
    SELECT count(*) INTO actual FROM attempts;
    IF expected <> actual THEN
        RAISE EXCEPTION 'verify: attempts % <> %', actual, expected;
    END IF;

    expected := (SELECT count(*) FROM ocean_quest_challenges)
              + (SELECT count(*) FROM (SELECT source_round_id FROM fish_rescue_challenges
                                       UNION SELECT source_round_id FROM fish_rescue_challenge_reservations) u);
    SELECT count(*) INTO actual FROM challenges;
    IF expected <> actual THEN
        RAISE EXCEPTION 'verify: challenges % <> %', actual, expected;
    END IF;
    IF (SELECT count(*) FROM challenges WHERE kind = 'FISH_RESCUE' AND status NOT IN ('RESERVED','PROVIDER_FAILED')) <>
       (SELECT count(*) FROM fish_rescue_challenges) THEN
        RAISE EXCEPTION 'verify: fish rescue challenge rows differ';
    END IF;
    IF (SELECT count(*) FROM challenges WHERE reservation_token IS NOT NULL) <>
       (SELECT count(*) FROM fish_rescue_challenge_reservations) THEN
        RAISE EXCEPTION 'verify: reservation rows differ';
    END IF;

    IF (SELECT count(*) FROM point_ledger WHERE entry_type = 'EARN') <> (SELECT count(*) FROM reward_ledger_entries WHERE entry_type = 'EARN') THEN
        RAISE EXCEPTION 'verify: EARN rows differ';
    END IF;
    IF (SELECT count(*) FROM point_ledger WHERE entry_type = 'SPEND') <> (SELECT count(*) FROM reward_ledger_entries WHERE entry_type = 'SPEND') THEN
        RAISE EXCEPTION 'verify: SPEND rows differ';
    END IF;
    -- balances and leaderboard totals must be identical per player
    IF EXISTS (
        (SELECT player_id, entry_type, sum(points) FROM point_ledger GROUP BY 1, 2
         EXCEPT SELECT player_id, entry_type, sum(points) FROM reward_ledger_entries GROUP BY 1, 2)
        UNION ALL
        (SELECT player_id, entry_type, sum(points) FROM reward_ledger_entries GROUP BY 1, 2
         EXCEPT SELECT player_id, entry_type, sum(points) FROM point_ledger GROUP BY 1, 2)) THEN
        RAISE EXCEPTION 'verify: per-player balances differ';
    END IF;
    IF EXISTS (
        (SELECT player_id, source, sum(points) FROM point_ledger WHERE entry_type = 'EARN' AND source <> 'FISH_RESCUE' GROUP BY 1, 2
         EXCEPT SELECT player_id, game_type, sum(points) FROM score_awards GROUP BY 1, 2)
        UNION ALL
        (SELECT player_id, game_type, sum(points) FROM score_awards GROUP BY 1, 2
         EXCEPT SELECT player_id, source, sum(points) FROM point_ledger WHERE entry_type = 'EARN' GROUP BY 1, 2)) THEN
        RAISE EXCEPTION 'verify: per-player leaderboard totals differ';
    END IF;
    IF (SELECT count(*) FROM point_ledger p JOIN reward_redemptions r ON r.id = p.id
         WHERE p.reward_code <> r.reward_code OR p.points <> r.cost OR p.occurred_at <> r.redeemed_at) > 0 THEN
        RAISE EXCEPTION 'verify: redemption rows differ';
    END IF;

    IF (SELECT count(*) FROM player_achievements) <>
       (SELECT count(*) FROM reward_achievement_unlocks) + (SELECT count(*) FROM ocean_quest_achievements) THEN
        RAISE EXCEPTION 'verify: achievements differ';
    END IF;

    IF (SELECT count(*) FROM (SELECT key FROM domain_event_outbox, jsonb_object_keys(consumed_by) key) k)
       <> (SELECT count(*) FROM processed_domain_events) THEN
        RAISE EXCEPTION 'verify: processed event marks differ';
    END IF;
END $$;

-- ---------------------------------------------------------------------------------------------------------------
-- 11. Drop the old tables (CASCADE only removes foreign keys that pointed at them), then re-point the survivors.
-- ---------------------------------------------------------------------------------------------------------------
DROP TABLE player_game_statistics, processed_domain_events,
           score_awards, reward_ledger_entries, reward_redemptions, reward_achievement_unlocks, ocean_quest_achievements,
           codebreak_guesses, word_scramble_attempts, fish_rescue_attempts, ocean_quest_attempts,
           codebreak_puzzles, word_scramble_puzzles,
           fish_rescue_challenge_reservations, fish_rescue_challenges, ocean_quest_challenges,
           player_avatars, player_settings, player_profiles, users
    CASCADE;

ALTER TABLE ocean_quest_runs ADD CONSTRAINT fk_ocean_quest_runs_player FOREIGN KEY (player_id) REFERENCES players(id);
DROP INDEX IF EXISTS idx_external_identities_user;   -- uk_external_identities_user_provider already covers user_id
ALTER TABLE external_identities ADD CONSTRAINT fk_external_identities_user FOREIGN KEY (user_id) REFERENCES players(user_id);

-- ---------------------------------------------------------------------------------------------------------------
-- 12. Statistics are derived, not stored. Same name and columns as the old table; the JPA entity becomes read-only.
--     (wins/losses are the rounds that ended SOLVED / FAILED, which is exactly what the old projector counted)
-- ---------------------------------------------------------------------------------------------------------------
CREATE VIEW player_game_statistics AS
SELECT md5(s.player_id::text || ':' || s.game_type)::uuid AS id,
       s.player_id,
       s.game_type,
       count(*)::int AS games_played,
       (count(*) FILTER (WHERE r.status = 'SOLVED'))::int AS games_won,
       (count(*) FILTER (WHERE r.status = 'FAILED'))::int AS games_lost,
       COALESCE(sum(r.earned_score) FILTER (WHERE r.status = 'SOLVED'), 0)::bigint AS total_score,
       COALESCE(max(r.earned_score) FILTER (WHERE r.status = 'SOLVED'), 0)::int AS best_score,
       max(r.completed_at) AS updated_at
  FROM game_rounds r
  JOIN game_sessions s ON s.id = r.game_session_id
 WHERE r.status IN ('SOLVED','FAILED')
 GROUP BY s.player_id, s.game_type;
