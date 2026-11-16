-- Target schema after V27 (generated with pg_dump --schema-only from a database migrated V1..V27; reference only, Flyway applies V27__consolidate_schema.sql).

\restrict 3kETbsBzNHnNs65SrX1j5ozJYXvwGwnmOlouUCkh9Q4Klmvq0ey2VYz3x3cqeel

CREATE TABLE public.attempts (
    id uuid NOT NULL,
    kind character varying(16) NOT NULL,
    round_id uuid,
    challenge_id uuid,
    request_id uuid NOT NULL,
    attempt_number integer NOT NULL,
    correct boolean NOT NULL,
    detail jsonb NOT NULL,
    created_at timestamp with time zone NOT NULL,
    CONSTRAINT attempts_attempt_number_check CHECK ((attempt_number > 0)),
    CONSTRAINT attempts_detail_check CHECK ((jsonb_typeof(detail) = 'object'::text)),
    CONSTRAINT attempts_kind_check CHECK (((kind)::text = ANY ((ARRAY['CODEBREAK'::character varying, 'WORD_SCRAMBLE'::character varying, 'FISH_RESCUE'::character varying, 'OCEAN_QUEST'::character varying])::text[]))),
    CONSTRAINT ck_attempts_parent CHECK (((((kind)::text = ANY ((ARRAY['CODEBREAK'::character varying, 'WORD_SCRAMBLE'::character varying])::text[])) AND (round_id IS NOT NULL) AND (challenge_id IS NULL)) OR (((kind)::text = ANY ((ARRAY['FISH_RESCUE'::character varying, 'OCEAN_QUEST'::character varying])::text[])) AND (challenge_id IS NOT NULL) AND (round_id IS NULL))))
);

CREATE TABLE public.challenges (
    id uuid NOT NULL,
    kind character varying(16) NOT NULL,
    player_id uuid NOT NULL,
    status character varying(16) NOT NULL,
    image_url character varying(2048),
    expected_fish_count integer,
    expected_chest_count integer,
    attempts_used integer DEFAULT 0 NOT NULL,
    max_attempts integer,
    earned_points integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone NOT NULL,
    deadline_at timestamp with time zone,
    closed_at timestamp with time zone,
    run_id uuid,
    "position" integer,
    game_session_id uuid,
    source_round_id uuid,
    reward_applied_at timestamp with time zone,
    reservation_token uuid,
    reservation_attempt integer,
    reservation_updated_at timestamp with time zone,
    reservation_completed_at timestamp with time zone,
    lease_expires_at timestamp with time zone,
    last_failure_code character varying(64),
    CONSTRAINT challenges_attempts_used_check CHECK ((attempts_used >= 0)),
    CONSTRAINT challenges_earned_points_check CHECK ((earned_points >= 0)),
    CONSTRAINT challenges_expected_chest_count_check CHECK ((expected_chest_count >= 0)),
    CONSTRAINT challenges_expected_fish_count_check CHECK ((expected_fish_count >= 0)),
    CONSTRAINT challenges_kind_check CHECK (((kind)::text = ANY ((ARRAY['FISH_RESCUE'::character varying, 'OCEAN_QUEST'::character varying])::text[]))),
    CONSTRAINT challenges_max_attempts_check CHECK ((max_attempts > 0)),
    CONSTRAINT challenges_position_check CHECK (("position" >= 0)),
    CONSTRAINT challenges_reservation_attempt_check CHECK ((reservation_attempt > 0)),
    CONSTRAINT ck_challenges_deadline CHECK (((deadline_at IS NULL) OR (deadline_at > created_at))),
    CONSTRAINT ck_challenges_ocean CHECK ((((kind)::text <> 'OCEAN_QUEST'::text) OR (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'SOLVED'::character varying, 'FAILED'::character varying, 'TIMED_OUT'::character varying])::text[])) AND (run_id IS NOT NULL) AND ("position" IS NOT NULL) AND (max_attempts IS NOT NULL) AND (image_url IS NOT NULL) AND (expected_fish_count IS NOT NULL) AND (expected_chest_count IS NOT NULL) AND (deadline_at IS NOT NULL) AND (game_session_id IS NULL) AND (source_round_id IS NULL) AND (reward_applied_at IS NULL) AND (reservation_token IS NULL) AND (lease_expires_at IS NULL)))),
    CONSTRAINT ck_challenges_rescue CHECK ((((kind)::text <> 'FISH_RESCUE'::text) OR (((status)::text = ANY ((ARRAY['RESERVED'::character varying, 'PROVIDER_FAILED'::character varying, 'ACTIVE'::character varying, 'COMPLETED'::character varying, 'FAILED'::character varying, 'EXPIRED'::character varying])::text[])) AND (game_session_id IS NOT NULL) AND (source_round_id IS NOT NULL) AND (run_id IS NULL) AND ("position" IS NULL) AND (max_attempts IS NULL) AND ((((status)::text = ANY ((ARRAY['RESERVED'::character varying, 'PROVIDER_FAILED'::character varying])::text[])) AND (reservation_token IS NOT NULL) AND (lease_expires_at IS NOT NULL) AND (image_url IS NULL) AND (expected_fish_count IS NULL) AND (expected_chest_count IS NULL) AND (deadline_at IS NULL)) OR (((status)::text <> ALL ((ARRAY['RESERVED'::character varying, 'PROVIDER_FAILED'::character varying])::text[])) AND (image_url IS NOT NULL) AND (expected_fish_count IS NOT NULL) AND (expected_chest_count IS NOT NULL) AND (deadline_at IS NOT NULL)))))),
    CONSTRAINT ck_challenges_reward CHECK (((reward_applied_at IS NULL) OR ((status)::text = 'COMPLETED'::text)))
);

CREATE TABLE public.domain_event_outbox (
    id uuid NOT NULL,
    event_type character varying(100) NOT NULL,
    aggregate_type character varying(100) NOT NULL,
    aggregate_id uuid NOT NULL,
    payload text NOT NULL,
    status character varying(20) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    processed_at timestamp with time zone,
    attempts integer DEFAULT 0 NOT NULL,
    next_attempt_at timestamp with time zone NOT NULL,
    last_error character varying(512),
    locked_at timestamp with time zone,
    consumed_by jsonb DEFAULT '{}'::jsonb NOT NULL,
    CONSTRAINT ck_outbox_consumed_by CHECK ((jsonb_typeof(consumed_by) = 'object'::text)),
    CONSTRAINT domain_event_outbox_attempts_check CHECK ((attempts >= 0)),
    CONSTRAINT domain_event_outbox_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'PROCESSING'::character varying, 'COMPLETED'::character varying, 'FAILED'::character varying])::text[])))
);

CREATE TABLE public.external_identities (
    id uuid NOT NULL,
    user_id uuid NOT NULL,
    provider character varying(20) NOT NULL,
    subject character varying(255) NOT NULL,
    created_at timestamp with time zone NOT NULL
);

CREATE TABLE public.game_rounds (
    id uuid NOT NULL,
    game_session_id uuid NOT NULL,
    round_number integer NOT NULL,
    status character varying(20) NOT NULL,
    started_at timestamp with time zone,
    deadline_at timestamp with time zone,
    completed_at timestamp with time zone,
    attempts_used integer DEFAULT 0 NOT NULL,
    version bigint NOT NULL,
    recovery_available boolean DEFAULT false NOT NULL,
    recovery_consumed boolean DEFAULT false NOT NULL,
    base_score integer,
    attempt_bonus integer,
    time_bonus integer,
    bonus_attempts integer DEFAULT 0 NOT NULL,
    attempts_exhausted boolean DEFAULT false NOT NULL,
    puzzle jsonb,
    earned_score integer GENERATED ALWAYS AS (((base_score + attempt_bonus) + time_bonus)) STORED,
    CONSTRAINT ck_game_rounds_bonus CHECK ((bonus_attempts >= 0)),
    CONSTRAINT ck_game_rounds_puzzle CHECK (((puzzle IS NULL) OR (jsonb_typeof(puzzle) = 'object'::text))),
    CONSTRAINT ck_game_rounds_status CHECK (((status)::text = ANY ((ARRAY['PREPARING'::character varying, 'ACTIVE'::character varying, 'SOLVED'::character varying, 'EXPIRED'::character varying, 'FAILED'::character varying])::text[]))),
    CONSTRAINT game_rounds_attempts_used_check CHECK ((attempts_used >= 0)),
    CONSTRAINT game_rounds_round_number_check CHECK ((round_number > 0))
);

CREATE TABLE public.game_sessions (
    id uuid NOT NULL,
    player_id uuid NOT NULL,
    game_type character varying(32) NOT NULL,
    difficulty character varying(16) NOT NULL,
    status character varying(16) NOT NULL,
    remaining_lives integer NOT NULL,
    score integer NOT NULL,
    started_at timestamp with time zone NOT NULL,
    deadline timestamp with time zone NOT NULL,
    version bigint NOT NULL,
    current_round_number integer DEFAULT 0 NOT NULL,
    completed_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    recovery_count integer DEFAULT 0 NOT NULL,
    recovery_source_round_id uuid,
    CONSTRAINT ck_game_sessions_difficulty CHECK (((difficulty)::text = ANY ((ARRAY['EASY'::character varying, 'MEDIUM'::character varying, 'HARD'::character varying])::text[]))),
    CONSTRAINT ck_game_sessions_round CHECK ((current_round_number >= 0)),
    CONSTRAINT ck_game_sessions_status CHECK (((status)::text = ANY ((ARRAY['PREPARING'::character varying, 'ACTIVE'::character varying, 'RECOVERY_PENDING'::character varying, 'COMPLETED'::character varying, 'FAILED'::character varying, 'ABANDONED'::character varying])::text[]))),
    CONSTRAINT ck_game_sessions_type CHECK (((game_type)::text = ANY ((ARRAY['CODEBREAK'::character varying, 'WORD_SCRAMBLE'::character varying, 'FISH_RESCUE'::character varying])::text[]))),
    CONSTRAINT game_sessions_recovery_count_check CHECK ((recovery_count >= 0)),
    CONSTRAINT game_sessions_remaining_lives_check CHECK ((remaining_lives >= 0)),
    CONSTRAINT game_sessions_score_check CHECK ((score >= 0))
);

CREATE TABLE public.ocean_quest_runs (
    id uuid NOT NULL,
    player_id uuid NOT NULL,
    mission_code character varying(40) NOT NULL,
    status character varying(16) NOT NULL,
    total_challenges integer NOT NULL,
    finished_challenges integer DEFAULT 0 NOT NULL,
    correct_count integer DEFAULT 0 NOT NULL,
    score integer DEFAULT 0 NOT NULL,
    current_streak integer DEFAULT 0 NOT NULL,
    best_streak integer DEFAULT 0 NOT NULL,
    started_at timestamp with time zone NOT NULL,
    completed_at timestamp with time zone,
    CONSTRAINT ck_ocean_quest_runs_progress CHECK ((finished_challenges <= total_challenges)),
    CONSTRAINT ocean_quest_runs_best_streak_check CHECK ((best_streak >= 0)),
    CONSTRAINT ocean_quest_runs_correct_count_check CHECK ((correct_count >= 0)),
    CONSTRAINT ocean_quest_runs_current_streak_check CHECK ((current_streak >= 0)),
    CONSTRAINT ocean_quest_runs_finished_challenges_check CHECK ((finished_challenges >= 0)),
    CONSTRAINT ocean_quest_runs_score_check CHECK ((score >= 0)),
    CONSTRAINT ocean_quest_runs_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'PASSED'::character varying, 'FAILED'::character varying, 'ABANDONED'::character varying])::text[]))),
    CONSTRAINT ocean_quest_runs_total_challenges_check CHECK ((total_challenges > 0))
);

CREATE TABLE public.player_achievements (
    id uuid NOT NULL,
    player_id uuid NOT NULL,
    code character varying(40) NOT NULL,
    unlocked_at timestamp with time zone NOT NULL
);

CREATE VIEW public.player_game_statistics AS
 SELECT (md5((((s.player_id)::text || ':'::text) || (s.game_type)::text)))::uuid AS id,
    s.player_id,
    s.game_type,
    (count(*))::integer AS games_played,
    (count(*) FILTER (WHERE ((r.status)::text = 'SOLVED'::text)))::integer AS games_won,
    (count(*) FILTER (WHERE ((r.status)::text = 'FAILED'::text)))::integer AS games_lost,
    COALESCE(sum(r.earned_score) FILTER (WHERE ((r.status)::text = 'SOLVED'::text)), (0)::bigint) AS total_score,
    COALESCE(max(r.earned_score) FILTER (WHERE ((r.status)::text = 'SOLVED'::text)), 0) AS best_score,
    max(r.completed_at) AS updated_at
   FROM (public.game_rounds r
     JOIN public.game_sessions s ON ((s.id = r.game_session_id)))
  WHERE ((r.status)::text = ANY ((ARRAY['SOLVED'::character varying, 'FAILED'::character varying])::text[]))
  GROUP BY s.player_id, s.game_type;

CREATE TABLE public.players (
    id uuid NOT NULL,
    user_id uuid NOT NULL,
    email character varying(254) NOT NULL,
    username character varying(32) NOT NULL,
    password_hash character varying(100) NOT NULL,
    role character varying(20) NOT NULL,
    enabled boolean NOT NULL,
    failed_login_attempts integer DEFAULT 0 NOT NULL,
    locked_until timestamp with time zone,
    display_name character varying(32) NOT NULL,
    avatar_key character varying(32) NOT NULL,
    level integer NOT NULL,
    experience_points bigint NOT NULL,
    avatar_updated_at timestamp with time zone,
    avatar_content_type character varying(32),
    avatar_size_bytes integer,
    avatar_sha256 character varying(64),
    avatar_data bytea,
    text_size character varying(8) DEFAULT 'MEDIUM'::character varying NOT NULL,
    reduced_motion boolean DEFAULT false NOT NULL,
    preferred_difficulty character varying(8) DEFAULT 'EASY'::character varying NOT NULL,
    reward_alerts boolean DEFAULT true NOT NULL,
    leaderboard_alerts boolean DEFAULT true NOT NULL,
    weekly_digest boolean DEFAULT false NOT NULL,
    show_on_leaderboard boolean DEFAULT true NOT NULL,
    settings_updated_at timestamp with time zone,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    CONSTRAINT ck_players_avatar CHECK ((((avatar_data IS NULL) AND (avatar_content_type IS NULL) AND (avatar_size_bytes IS NULL) AND (avatar_sha256 IS NULL)) OR ((avatar_data IS NOT NULL) AND (avatar_updated_at IS NOT NULL) AND (avatar_sha256 IS NOT NULL) AND ((avatar_content_type)::text = ANY ((ARRAY['image/jpeg'::character varying, 'image/png'::character varying, 'image/webp'::character varying])::text[])) AND ((avatar_size_bytes >= 1) AND (avatar_size_bytes <= 2097152))))),
    CONSTRAINT players_experience_points_check CHECK ((experience_points >= 0)),
    CONSTRAINT players_failed_login_attempts_check CHECK ((failed_login_attempts >= 0)),
    CONSTRAINT players_level_check CHECK ((level >= 1)),
    CONSTRAINT players_preferred_difficulty_check CHECK (((preferred_difficulty)::text = ANY ((ARRAY['EASY'::character varying, 'MEDIUM'::character varying, 'HARD'::character varying])::text[]))),
    CONSTRAINT players_role_check CHECK (((role)::text = ANY ((ARRAY['PLAYER'::character varying, 'ADMIN'::character varying])::text[]))),
    CONSTRAINT players_text_size_check CHECK (((text_size)::text = ANY ((ARRAY['SMALL'::character varying, 'MEDIUM'::character varying, 'LARGE'::character varying])::text[])))
);

CREATE TABLE public.point_ledger (
    id uuid NOT NULL,
    player_id uuid NOT NULL,
    entry_type character varying(16) NOT NULL,
    points integer NOT NULL,
    source character varying(32) NOT NULL,
    event_id uuid,
    reward_code character varying(32),
    occurred_at timestamp with time zone NOT NULL,
    CONSTRAINT ck_point_ledger_shape CHECK (((((entry_type)::text = 'EARN'::text) AND (event_id IS NOT NULL) AND (reward_code IS NULL) AND ((source)::text = ANY ((ARRAY['CODEBREAK'::character varying, 'WORD_SCRAMBLE'::character varying, 'FISH_RESCUE'::character varying, 'OCEAN_QUEST'::character varying])::text[]))) OR (((entry_type)::text = 'SPEND'::text) AND (event_id IS NULL) AND (reward_code IS NOT NULL) AND ((source)::text = 'REDEMPTION'::text)))),
    CONSTRAINT point_ledger_entry_type_check CHECK (((entry_type)::text = ANY ((ARRAY['EARN'::character varying, 'SPEND'::character varying])::text[]))),
    CONSTRAINT point_ledger_points_check CHECK ((points > 0))
);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT attempts_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT challenges_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.domain_event_outbox
    ADD CONSTRAINT domain_event_outbox_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.external_identities
    ADD CONSTRAINT external_identities_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.game_rounds
    ADD CONSTRAINT game_rounds_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.game_sessions
    ADD CONSTRAINT game_sessions_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.ocean_quest_runs
    ADD CONSTRAINT ocean_quest_runs_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.player_achievements
    ADD CONSTRAINT player_achievements_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.players
    ADD CONSTRAINT players_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.point_ledger
    ADD CONSTRAINT point_ledger_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT uk_attempts_challenge_number UNIQUE (challenge_id, attempt_number);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT uk_attempts_challenge_request UNIQUE (challenge_id, request_id);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT uk_attempts_round_number UNIQUE (round_id, attempt_number);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT uk_attempts_round_request UNIQUE (round_id, request_id);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT uk_challenges_reservation_token UNIQUE (reservation_token);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT uk_challenges_run_position UNIQUE (run_id, "position");

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT uk_challenges_source_round UNIQUE (source_round_id);

ALTER TABLE ONLY public.external_identities
    ADD CONSTRAINT uk_external_identities_provider_subject UNIQUE (provider, subject);

ALTER TABLE ONLY public.external_identities
    ADD CONSTRAINT uk_external_identities_user_provider UNIQUE (user_id, provider);

ALTER TABLE ONLY public.game_rounds
    ADD CONSTRAINT uk_game_rounds_session_number UNIQUE (game_session_id, round_number);

ALTER TABLE ONLY public.game_sessions
    ADD CONSTRAINT uk_game_sessions_id_player UNIQUE (id, player_id);

ALTER TABLE ONLY public.ocean_quest_runs
    ADD CONSTRAINT uk_ocean_quest_runs_id_player UNIQUE (id, player_id);

ALTER TABLE ONLY public.player_achievements
    ADD CONSTRAINT uk_player_achievements UNIQUE (player_id, code);

ALTER TABLE ONLY public.players
    ADD CONSTRAINT uk_players_email UNIQUE (email);

ALTER TABLE ONLY public.players
    ADD CONSTRAINT uk_players_user UNIQUE (user_id);

ALTER TABLE ONLY public.players
    ADD CONSTRAINT uk_players_username UNIQUE (username);

ALTER TABLE ONLY public.point_ledger
    ADD CONSTRAINT uk_point_ledger_event UNIQUE (event_id);

CREATE INDEX idx_challenges_ocean_overdue ON public.challenges USING btree (deadline_at) WHERE (((kind)::text = 'OCEAN_QUEST'::text) AND ((status)::text = 'ACTIVE'::text));

CREATE INDEX idx_challenges_player ON public.challenges USING btree (player_id, kind);

CREATE INDEX idx_challenges_reservation_lease ON public.challenges USING btree (lease_expires_at) WHERE ((status)::text = 'RESERVED'::text);

CREATE INDEX idx_challenges_session ON public.challenges USING btree (game_session_id) WHERE (game_session_id IS NOT NULL);

CREATE INDEX idx_domain_event_outbox_claim ON public.domain_event_outbox USING btree (status, next_attempt_at, created_at);

CREATE INDEX idx_game_rounds_session_status ON public.game_rounds USING btree (game_session_id, status);

CREATE INDEX idx_game_sessions_player_active_started ON public.game_sessions USING btree (player_id, started_at DESC) WHERE ((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'RECOVERY_PENDING'::character varying])::text[]));

CREATE INDEX idx_game_sessions_player_status ON public.game_sessions USING btree (player_id, status);

CREATE INDEX idx_ocean_quest_runs_leaderboard ON public.ocean_quest_runs USING btree (mission_code, status, score);

CREATE INDEX idx_ocean_quest_runs_player ON public.ocean_quest_runs USING btree (player_id, mission_code, status);

CREATE INDEX idx_players_hidden ON public.players USING btree (id) WHERE (show_on_leaderboard = false);

CREATE INDEX idx_point_ledger_board ON public.point_ledger USING btree (source, occurred_at) INCLUDE (player_id, points) WHERE ((entry_type)::text = 'EARN'::text);

CREATE INDEX idx_point_ledger_board_time ON public.point_ledger USING btree (occurred_at) INCLUDE (player_id, points, source) WHERE ((entry_type)::text = 'EARN'::text);

CREATE INDEX idx_point_ledger_player ON public.point_ledger USING btree (player_id, entry_type);

CREATE INDEX idx_point_ledger_redemptions ON public.point_ledger USING btree (player_id, occurred_at DESC) WHERE ((entry_type)::text = 'SPEND'::text);

CREATE UNIQUE INDEX uk_challenges_one_active_per_run ON public.challenges USING btree (run_id) WHERE (((kind)::text = 'OCEAN_QUEST'::text) AND ((status)::text = 'ACTIVE'::text));

CREATE UNIQUE INDEX uk_ocean_quest_one_active_run ON public.ocean_quest_runs USING btree (player_id, mission_code) WHERE ((status)::text = 'ACTIVE'::text);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT attempts_challenge_id_fkey FOREIGN KEY (challenge_id) REFERENCES public.challenges(id);

ALTER TABLE ONLY public.attempts
    ADD CONSTRAINT attempts_round_id_fkey FOREIGN KEY (round_id) REFERENCES public.game_rounds(id);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT challenges_player_id_fkey FOREIGN KEY (player_id) REFERENCES public.players(id);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT challenges_source_round_id_fkey FOREIGN KEY (source_round_id) REFERENCES public.game_rounds(id);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT fk_challenges_run FOREIGN KEY (run_id, player_id) REFERENCES public.ocean_quest_runs(id, player_id);

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT fk_challenges_session FOREIGN KEY (game_session_id, player_id) REFERENCES public.game_sessions(id, player_id);

ALTER TABLE ONLY public.external_identities
    ADD CONSTRAINT fk_external_identities_user FOREIGN KEY (user_id) REFERENCES public.players(user_id);

ALTER TABLE ONLY public.game_sessions
    ADD CONSTRAINT fk_game_sessions_player FOREIGN KEY (player_id) REFERENCES public.players(id);

ALTER TABLE ONLY public.ocean_quest_runs
    ADD CONSTRAINT fk_ocean_quest_runs_player FOREIGN KEY (player_id) REFERENCES public.players(id);

ALTER TABLE ONLY public.game_rounds
    ADD CONSTRAINT game_rounds_game_session_id_fkey FOREIGN KEY (game_session_id) REFERENCES public.game_sessions(id);

ALTER TABLE ONLY public.game_sessions
    ADD CONSTRAINT game_sessions_recovery_source_round_id_fkey FOREIGN KEY (recovery_source_round_id) REFERENCES public.game_rounds(id);

ALTER TABLE ONLY public.player_achievements
    ADD CONSTRAINT player_achievements_player_id_fkey FOREIGN KEY (player_id) REFERENCES public.players(id);

ALTER TABLE ONLY public.point_ledger
    ADD CONSTRAINT point_ledger_player_id_fkey FOREIGN KEY (player_id) REFERENCES public.players(id);

\unrestrict 3kETbsBzNHnNs65SrX1j5ozJYXvwGwnmOlouUCkh9Q4Klmvq0ey2VYz3x3cqeel

