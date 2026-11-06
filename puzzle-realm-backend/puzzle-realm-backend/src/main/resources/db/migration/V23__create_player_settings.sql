-- Settings bounded context. One row per player, created lazily on the first save; a missing row means "all defaults",
-- so registration does not need to know this module exists.
CREATE TABLE player_settings (
    player_id UUID PRIMARY KEY REFERENCES player_profiles(id),
    text_size VARCHAR(8) NOT NULL CHECK (text_size IN ('SMALL','MEDIUM','LARGE')),
    reduced_motion BOOLEAN NOT NULL,
    preferred_difficulty VARCHAR(8) NOT NULL CHECK (preferred_difficulty IN ('EASY','MEDIUM','HARD')),
    reward_alerts BOOLEAN NOT NULL,
    leaderboard_alerts BOOLEAN NOT NULL,
    weekly_digest BOOLEAN NOT NULL,
    show_on_leaderboard BOOLEAN NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
-- The leaderboard anti-joins on hidden players only.
CREATE INDEX idx_player_settings_hidden ON player_settings(player_id) WHERE show_on_leaderboard = FALSE;
