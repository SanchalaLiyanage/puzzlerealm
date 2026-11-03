CREATE TABLE game_sessions (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL,
    game_type VARCHAR(32) NOT NULL,
    difficulty VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    remaining_lives INTEGER NOT NULL CHECK (remaining_lives >= 0),
    score INTEGER NOT NULL CHECK (score >= 0),
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deadline TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);
CREATE INDEX idx_game_sessions_player_status ON game_sessions(player_id, status);
