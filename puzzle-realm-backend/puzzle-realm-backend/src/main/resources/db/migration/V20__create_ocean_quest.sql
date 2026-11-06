-- Ocean Quest: standalone Fish API missions. Independent of game_sessions (which also drive the Fish Rescue recovery flow).
CREATE TABLE ocean_quest_runs (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    mission_code VARCHAR(40) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE','PASSED','FAILED','ABANDONED')),
    total_challenges INTEGER NOT NULL CHECK (total_challenges > 0),
    finished_challenges INTEGER NOT NULL DEFAULT 0 CHECK (finished_challenges >= 0),
    correct_count INTEGER NOT NULL DEFAULT 0 CHECK (correct_count >= 0),
    score INTEGER NOT NULL DEFAULT 0 CHECK (score >= 0),
    current_streak INTEGER NOT NULL DEFAULT 0 CHECK (current_streak >= 0),
    best_streak INTEGER NOT NULL DEFAULT 0 CHECK (best_streak >= 0),
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE,
    -- "playerId:mission" while ACTIVE, NULL afterwards: a portable "one active run per mission" constraint.
    active_slot VARCHAR(80),
    CONSTRAINT uk_ocean_quest_active_slot UNIQUE (active_slot)
);
CREATE INDEX idx_ocean_quest_runs_player ON ocean_quest_runs(player_id, mission_code, status);
CREATE INDEX idx_ocean_quest_runs_leaderboard ON ocean_quest_runs(mission_code, status, score);

CREATE TABLE ocean_quest_challenges (
    id UUID PRIMARY KEY,
    run_id UUID NOT NULL REFERENCES ocean_quest_runs(id),
    position INTEGER NOT NULL CHECK (position >= 0),
    image_url VARCHAR(2048) NOT NULL,
    expected_fish_count INTEGER NOT NULL CHECK (expected_fish_count >= 0),
    expected_chest_count INTEGER NOT NULL CHECK (expected_chest_count >= 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE','SOLVED','FAILED','TIMED_OUT')),
    attempts_used INTEGER NOT NULL DEFAULT 0 CHECK (attempts_used >= 0),
    max_attempts INTEGER NOT NULL CHECK (max_attempts > 0),
    issued_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deadline_at TIMESTAMP WITH TIME ZONE NOT NULL,
    closed_at TIMESTAMP WITH TIME ZONE,
    earned_points INTEGER NOT NULL DEFAULT 0 CHECK (earned_points >= 0),
    CONSTRAINT uk_ocean_quest_challenge_position UNIQUE (run_id, position),
    CONSTRAINT ck_ocean_quest_challenge_deadline CHECK (deadline_at > issued_at)
);
CREATE INDEX idx_ocean_quest_challenges_overdue ON ocean_quest_challenges(status, deadline_at);

CREATE TABLE ocean_quest_attempts (
    id UUID PRIMARY KEY,
    challenge_id UUID NOT NULL REFERENCES ocean_quest_challenges(id),
    request_id UUID NOT NULL,
    attempt_number INTEGER NOT NULL CHECK (attempt_number > 0),
    submitted_fish_count INTEGER NOT NULL CHECK (submitted_fish_count >= 0),
    correct BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_ocean_quest_attempt_request UNIQUE (challenge_id, request_id)
);

CREATE TABLE ocean_quest_achievements (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    code VARCHAR(40) NOT NULL,
    unlocked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_ocean_quest_achievement UNIQUE (player_id, code)
);
