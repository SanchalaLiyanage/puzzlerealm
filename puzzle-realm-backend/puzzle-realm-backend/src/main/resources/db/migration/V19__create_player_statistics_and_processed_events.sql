-- Read model built from domain events, plus the ledger that makes event consumption idempotent.
CREATE TABLE player_game_statistics (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    game_type VARCHAR(32) NOT NULL,
    games_played INTEGER NOT NULL DEFAULT 0 CHECK (games_played >= 0),
    games_won INTEGER NOT NULL DEFAULT 0 CHECK (games_won >= 0),
    games_lost INTEGER NOT NULL DEFAULT 0 CHECK (games_lost >= 0),
    total_score BIGINT NOT NULL DEFAULT 0 CHECK (total_score >= 0),
    best_score INTEGER NOT NULL DEFAULT 0 CHECK (best_score >= 0),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_player_game_statistics UNIQUE (player_id, game_type)
);

CREATE TABLE processed_domain_events (
    id UUID PRIMARY KEY,
    consumer VARCHAR(100) NOT NULL,
    event_id UUID NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_processed_domain_event UNIQUE (consumer, event_id)
);
