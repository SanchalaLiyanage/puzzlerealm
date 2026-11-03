ALTER TABLE game_sessions ADD COLUMN recovery_count INTEGER NOT NULL DEFAULT 0 CHECK (recovery_count >= 0);
ALTER TABLE game_sessions ADD COLUMN recovery_source_round_id UUID REFERENCES game_rounds(id);
