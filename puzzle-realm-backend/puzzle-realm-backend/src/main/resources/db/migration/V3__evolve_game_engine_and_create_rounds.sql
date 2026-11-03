ALTER TABLE game_sessions ADD COLUMN current_round_number INTEGER NOT NULL DEFAULT 0;
ALTER TABLE game_sessions ADD COLUMN completed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE game_sessions ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE game_sessions ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE game_sessions ADD CONSTRAINT ck_game_sessions_round CHECK (current_round_number >= 0);
CREATE TABLE game_rounds (
  id UUID PRIMARY KEY,
  game_session_id UUID NOT NULL REFERENCES game_sessions(id),
  round_number INTEGER NOT NULL CHECK (round_number > 0),
  status VARCHAR(20) NOT NULL,
  started_at TIMESTAMP WITH TIME ZONE NOT NULL,
  deadline_at TIMESTAMP WITH TIME ZONE NOT NULL,
  completed_at TIMESTAMP WITH TIME ZONE,
  attempts_used INTEGER NOT NULL DEFAULT 0 CHECK (attempts_used >= 0),
  version BIGINT NOT NULL,
  CONSTRAINT uk_game_rounds_session_number UNIQUE(game_session_id, round_number)
);
CREATE INDEX idx_game_rounds_session_status ON game_rounds(game_session_id, status);
